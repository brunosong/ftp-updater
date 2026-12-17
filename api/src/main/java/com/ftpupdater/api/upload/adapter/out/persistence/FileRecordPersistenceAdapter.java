package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.upload.application.port.in.FileRecordSearchCondition;
import com.ftpupdater.api.upload.application.port.out.LoadFileRecordPort;
import com.ftpupdater.api.upload.application.port.out.SaveFileRecordPort;
import com.ftpupdater.api.upload.domain.FileRecord;
import com.ftpupdater.api.upload.domain.FolderPaths;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * [출력 어댑터] 기록 포트(SaveFileRecordPort, LoadFileRecordPort)를 JPA로 구현합니다.
 * 도메인 FileRecord ↔ DB용 FileRecordJpaEntity 를 서로 바꿔주는 일도 여기서 합니다.
 */
@Component
class FileRecordPersistenceAdapter implements SaveFileRecordPort, LoadFileRecordPort {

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
                record.fromFolderPath(), record.moveId());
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
        StringBuilder jpql = new StringBuilder("select r from FileRecordJpaEntity r where 1 = 1");
        Map<String, Object> parameters = new HashMap<>();

        if (condition.username() != null) {
            jpql.append(" and r.username = :username");
            parameters.put("username", condition.username());
        }
        if (condition.folderPath() != null && !FolderPaths.ROOT.equals(condition.folderPath())) {
            // 그 폴더 자신 + 하위 폴더 + 그 폴더에서 옮겨 나간 기록 ("/" 는 전체라서 조건 없음)
            jpql.append(" and (r.folderPath = :folderPath or r.folderPath like :folderChildren escape '\\'")
                .append(" or r.fromFolderPath = :folderPath or r.fromFolderPath like :folderChildren escape '\\')");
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
        if (condition.from() != null) {
            jpql.append(" and r.recordedAt >= :fromTime");
            parameters.put("fromTime", condition.from());
        }
        if (condition.to() != null) {
            jpql.append(" and r.recordedAt < :toTime");
            parameters.put("toTime", condition.to());
        }
        if (condition.beforeId() != null) {
            jpql.append(" and r.id < :beforeId"); // 다음 페이지 (키셋 페이징)
            parameters.put("beforeId", condition.beforeId());
        }
        jpql.append(" order by r.id desc");

        TypedQuery<FileRecordJpaEntity> query = entityManager.createQuery(jpql.toString(), FileRecordJpaEntity.class);
        for (Map.Entry<String, Object> parameter : parameters.entrySet()) {
            query.setParameter(parameter.getKey(), parameter.getValue());
        }
        query.setMaxResults(condition.size());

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
                e.getFromFolderPath(), e.getMoveId());
    }
}
