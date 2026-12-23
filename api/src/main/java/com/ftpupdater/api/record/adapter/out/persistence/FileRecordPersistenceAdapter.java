package com.ftpupdater.api.record.adapter.out.persistence;

import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.application.port.in.FileHistoryCondition;
import com.ftpupdater.api.record.application.port.in.FileRecordPosition;
import com.ftpupdater.api.record.application.port.in.FileRecordSearchCondition;
import com.ftpupdater.api.record.application.port.out.LoadFileRecordPort;
import com.ftpupdater.api.record.application.port.out.SaveFileRecordPort;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * [출력 어댑터] 기록 포트(SaveFileRecordPort, LoadFileRecordPort)를 JPA로 구현합니다.
 * 도메인 FileRecord ↔ DB용 FileRecordJpaEntity 를 서로 바꿔주는 일도 여기서 합니다.
 */
@Component
class FileRecordPersistenceAdapter implements SaveFileRecordPort, LoadFileRecordPort {

    /** 옮김 줄에만 만든 작은 인덱스를 타려면, 쿼리에도 "작업이 옮김"이라고 값으로 적혀 있어야 합니다. */
    private static final String IS_MOVE = "r.action = com.ftpupdater.api.record.FileAction.MOVE";

    /** 맨 위 폴더. 이 폴더로 검색하면 전체입니다. */
    private static final String ROOT_FOLDER = "/";

    private final FileRecordJpaRepository repository;
    private final EntityManager entityManager;

    FileRecordPersistenceAdapter(FileRecordJpaRepository repository, EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Override
    public FileRecord save(FileRecord record) {
        FileRecordJpaEntity entity = new FileRecordJpaEntity(
                record.username(), record.displayName(), record.action(),
                record.folderPath(), record.fileName(), record.fileSize(),
                record.clientIp(), record.clientVersion(), record.recordedAt(),
                record.fromFolderPath(), record.moveId(), record.uploadMode());
        return toDomain(repository.save(entity));
    }

    /**
     * 기록 검색. 조건이 있는 것만 쿼리에 붙입니다.
     *
     * "(:조건 is null or 칸 = :조건)" 처럼 한 쿼리에 모든 조건을 넣어 두지 않는 이유 (1억 줄 기준):
     *   - DB 가 "조건이 없을 수도 있는" 쿼리로 계획을 세워서 인덱스와 파티션 고르기(그 달만 읽기)를 잘 못 합니다.
     *   - PostgreSQL 은 값이 null 인 날짜 조건의 종류를 몰라서 오류를 냅니다.
     */
    @Override
    public List<FileRecord> search(FileRecordSearchCondition condition) {
        // 기간은 언제나 있음 (FileRecordService 가 확인). PostgreSQL 이 이 기간의 달 파티션만 읽습니다.
        StringBuilder jpql = new StringBuilder("select r from FileRecordJpaEntity r"
                + " where r.recordedAt >= :fromTime and r.recordedAt < :toTime");
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("fromTime", condition.from());
        parameters.put("toTime", condition.to());

        if (condition.username() != null) {
            jpql.append(" and r.username = :username");
            parameters.put("username", condition.username());
        }
        if (condition.folderPath() != null && !ROOT_FOLDER.equals(condition.folderPath())) {
            // 그 폴더 자신 + 하위 폴더 + 그 폴더에서 옮겨 나간 기록 ("/" 는 전체라서 조건 없음)
            jpql.append(" and (r.folderPath = :folderPath or r.folderPath like :folderChildren escape '\\'")
                .append(" or (" + IS_MOVE + " and (r.fromFolderPath = :folderPath")
                .append(" or r.fromFolderPath like :folderChildren escape '\\')))");
            parameters.put("folderPath", condition.folderPath());
            parameters.put("folderChildren", escapeLike(condition.folderPath()) + "/%");
        }
        if (condition.fileName() != null) {
            // 대소문자 구분 없이 "이 글자가 들어간 것"
            jpql.append(" and lower(r.fileName) like :fileNameLike escape '\\'");
            parameters.put("fileNameLike", "%" + escapeLike(condition.fileName().toLowerCase()) + "%");
        }
        if (condition.action() != null) {
            jpql.append(" and r.action = :action");
            parameters.put("action", condition.action());
        }
        return findNewestFirst(jpql, parameters, condition.before(), condition.size());
    }

    /**
     * 파일 하나의 이력. 두 가지를 따로 찾아서 합칩니다.
     *   1) 이 자리(폴더 + 이름)의 파일에 한 일
     *   2) 이 자리에서 다른 폴더로 옮겨 나간 일
     *
     * 한 쿼리에 "또는"으로 묶지 않는 이유 (1억 줄 기준): 묶으면 이 파일의 기록을 모두 읽고 정렬해야 합니다.
     * 나누면 각각 인덱스에서 최신 것부터 size 개만 읽고 멈춥니다. (V6__file_history_indexes.sql)
     */
    @Override
    public List<FileRecord> findFileHistory(FileHistoryCondition condition) {
        List<FileRecord> records = new ArrayList<>();
        records.addAll(findFileRecords("r.folderPath = :folderPath", condition));
        // 같은 폴더 안에서 옮긴 줄이 있더라도 1)에서 이미 나왔으므로 두 번 넣지 않음
        records.addAll(findFileRecords(IS_MOVE
                + " and r.fromFolderPath = :folderPath and r.folderPath <> :folderPath", condition));

        records.sort(Comparator.comparing(FileRecord::recordedAt).thenComparing(FileRecord::id).reversed());
        if (records.size() > condition.size()) {
            return new ArrayList<>(records.subList(0, condition.size()));
        }
        return records;
    }

    private List<FileRecord> findFileRecords(String folderCondition, FileHistoryCondition condition) {
        StringBuilder jpql = new StringBuilder("select r from FileRecordJpaEntity r where ")
                .append(folderCondition)
                .append(" and r.fileName = :fileName");
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("folderPath", condition.folderPath());
        parameters.put("fileName", condition.fileName());

        if (condition.username() != null) {
            jpql.append(" and r.username = :username");
            parameters.put("username", condition.username());
        }
        return findNewestFirst(jpql, parameters, condition.before(), condition.size());
    }

    /** 만들어 둔 쿼리에 "어디부터"(키셋 페이징)와 순서를 붙여서, 최근 것부터 size 개를 가져옵니다. */
    private List<FileRecord> findNewestFirst(StringBuilder jpql, Map<String, Object> parameters,
                                             FileRecordPosition before, int size) {
        if (before != null) {
            // 앞 조건(<=)은 인덱스에서 읽기 시작할 자리를 알려주고, 뒤 조건은 시각이 똑같은 기록 중 이미 본 것을 뺍니다.
            jpql.append(" and r.recordedAt <= :beforeTime and (r.recordedAt < :beforeTime or r.id < :beforeId)");
            parameters.put("beforeTime", before.recordedAt());
            parameters.put("beforeId", before.id());
        }
        jpql.append(" order by r.recordedAt desc, r.id desc");

        TypedQuery<FileRecordJpaEntity> query = entityManager.createQuery(jpql.toString(), FileRecordJpaEntity.class);
        for (Map.Entry<String, Object> parameter : parameters.entrySet()) {
            query.setParameter(parameter.getKey(), parameter.getValue());
        }
        query.setMaxResults(size);

        List<FileRecord> records = new ArrayList<>();
        for (FileRecordJpaEntity entity : query.getResultList()) {
            records.add(toDomain(entity));
        }
        return records;
    }

    /** LIKE 검색에서 특별한 뜻을 가진 글자(\, %, _)를 보통 글자로 바꿉니다. (예: "a_b" 가 "a?b" 처럼 동작하지 않게) */
    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static FileRecord toDomain(FileRecordJpaEntity e) {
        return new FileRecord(e.getId(), e.getUsername(), e.getDisplayName(), e.getAction(),
                e.getFolderPath(), e.getFileName(), e.getFileSize(),
                e.getClientIp(), e.getClientVersion(), e.getRecordedAt(),
                e.getFromFolderPath(), e.getMoveId(), e.getUploadMode());
    }
}
