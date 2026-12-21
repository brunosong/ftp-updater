package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.upload.application.port.out.PendingUploadPort;
import com.ftpupdater.api.upload.domain.PendingUpload;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * [출력 어댑터] 올리는 중 요청 포트(PendingUploadPort)를 JPA로 구현합니다.
 * 도메인 PendingUpload ↔ DB용 PendingUploadJpaEntity 를 서로 바꿔주는 일도 여기서 합니다.
 */
@Component
class PendingUploadPersistenceAdapter implements PendingUploadPort {

    private final PendingUploadJpaRepository repository;

    PendingUploadPersistenceAdapter(PendingUploadJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(PendingUpload pending) {
        repository.save(new PendingUploadJpaEntity(pending.uploadId(), pending.username(), pending.folderPath(),
                pending.fileName(), pending.fileSize(), pending.requestedAt(), pending.expiresAt()));
    }

    @Override
    public Optional<PendingUpload> find(String uploadId) {
        Optional<PendingUploadJpaEntity> found = repository.findById(uploadId);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(toDomain(found.get()));
    }

    @Override
    @Transactional
    public boolean delete(String uploadId) {
        int deletedCount = repository.deleteByUploadId(uploadId);
        return deletedCount == 1;
    }

    @Override
    public List<PendingUpload> findExpired(Instant now, int limit) {
        List<PendingUpload> expired = new ArrayList<>();
        for (PendingUploadJpaEntity entity : repository.findByExpiresAtLessThanOrderByExpiresAt(now, Limit.of(limit))) {
            expired.add(toDomain(entity));
        }
        return expired;
    }

    private static PendingUpload toDomain(PendingUploadJpaEntity entity) {
        return new PendingUpload(entity.getUploadId(), entity.getUsername(), entity.getFolderPath(),
                entity.getFileName(), entity.getFileSize(), entity.getRequestedAt(), entity.getExpiresAt());
    }
}
