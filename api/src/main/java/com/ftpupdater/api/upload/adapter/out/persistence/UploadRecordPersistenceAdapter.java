package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.upload.application.port.in.UploadSearchCondition;
import com.ftpupdater.api.upload.application.port.out.LoadUploadRecordPort;
import com.ftpupdater.api.upload.application.port.out.SaveUploadRecordPort;
import com.ftpupdater.api.upload.domain.UploadAction;
import com.ftpupdater.api.upload.domain.UploadRecord;
import com.ftpupdater.api.upload.domain.UploadStatus;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * [출력 어댑터] 출력 포트(LoadUploadRecordPort, SaveUploadRecordPort)를 JPA로 구현합니다.
 * 도메인 UploadRecord ↔ DB용 UploadRecordJpaEntity 를 서로 바꿔주는 일도 여기서 합니다.
 */
@Component
class UploadRecordPersistenceAdapter implements LoadUploadRecordPort, SaveUploadRecordPort {

    private final UploadRecordJpaRepository repository;

    UploadRecordPersistenceAdapter(UploadRecordJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<UploadRecord> findById(long uploadId) {
        return repository.findById(uploadId).map(UploadRecordPersistenceAdapter::toDomain);
    }

    @Override
    public boolean existsCompletedUpload(String folderPath, String fileName) {
        Optional<UploadRecordJpaEntity> latest = repository
                .findFirstByFolderPathAndFileNameAndStatusOrderByIdDesc(folderPath, fileName, UploadStatus.COMPLETED);
        if (latest.isEmpty()) {
            return false;
        }
        // 마지막으로 한 일이 "삭제"면 지금은 없는 파일입니다.
        return latest.get().getAction() != UploadAction.DELETE;
    }

    @Override
    public List<UploadRecord> search(UploadSearchCondition condition) {
        // 폴더 조건: "/images" 를 고르면 "/images" 자신과 "/images/..." 하위 폴더까지
        String folderChildren = null;
        if (condition.folderPath() != null) {
            folderChildren = escapeLike(condition.folderPath()) + "/%";
        }

        // 파일 이름 조건: 대소문자 구분 없이 "이 글자가 들어간 것"
        String fileNameLike = null;
        if (condition.fileName() != null) {
            fileNameLike = "%" + escapeLike(condition.fileName().toLowerCase()) + "%";
        }

        List<UploadRecordJpaEntity> entities = repository.search(
                condition.username(), condition.folderPath(), folderChildren, fileNameLike,
                condition.from(), condition.to(), condition.beforeId(),
                Limit.of(condition.size()));

        List<UploadRecord> records = new ArrayList<>();
        for (UploadRecordJpaEntity entity : entities) {
            records.add(toDomain(entity));
        }
        return records;
    }

    @Override
    public UploadRecord save(UploadRecord record) {
        return toDomain(repository.save(toEntity(record)));
    }

    /** LIKE 검색에서 특별한 뜻을 가진 글자(\, %, _)를 보통 글자로 바꿉니다. (예: "a_b" 가 "a?b" 처럼 동작하지 않게) */
    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static UploadRecord toDomain(UploadRecordJpaEntity e) {
        return UploadRecord.restore(e.getId(), e.getUsername(), e.getDisplayName(),
                e.getFileName(), e.getFileSize(), e.getFileHash(), e.getFolderPath(),
                e.getAction(), e.getClientIp(), e.getClientVersion(),
                e.getStartedAt(), e.getFinishedAt(), e.getStatus(), e.getFailReason());
    }

    private static UploadRecordJpaEntity toEntity(UploadRecord r) {
        return new UploadRecordJpaEntity(r.getId(), r.getUsername(), r.getDisplayName(),
                r.getFileName(), r.getFileSize(), r.getFileHash(), r.getFolderPath(),
                r.getAction(), r.getClientIp(), r.getClientVersion(),
                r.getStartedAt(), r.getFinishedAt(), r.getStatus(), r.getFailReason());
    }
}
