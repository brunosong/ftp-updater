package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.file.StorageFileState;
import com.ftpupdater.api.upload.application.port.out.PendingFtpUploadPort;
import com.ftpupdater.api.upload.domain.PendingFtpUpload;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * [출력 어댑터] 앱이 FTP 로 올리는 중인 요청 포트(PendingFtpUploadPort)를 JPA로 구현합니다.
 */
@Component
class PendingFtpUploadPersistenceAdapter implements PendingFtpUploadPort {

    private final PendingFtpUploadJpaRepository repository;

    PendingFtpUploadPersistenceAdapter(PendingFtpUploadJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(PendingFtpUpload pending) {
        repository.save(new PendingFtpUploadJpaEntity(pending));
    }

    @Override
    public Optional<PendingFtpUpload> find(String uploadId) {
        return repository.findById(uploadId).map(PendingFtpUploadJpaEntity::toDomain);
    }

    @Override
    @Transactional
    public boolean delete(String uploadId) {
        return repository.deleteByUploadId(uploadId) == 1;
    }

    @Override
    public List<PendingFtpUpload> findNext(String afterUploadId, int limit) {
        return repository.findByUploadIdGreaterThanOrderByUploadId(afterUploadId, Limit.of(limit)).stream()
                .map(PendingFtpUploadJpaEntity::toDomain).toList();
    }

    @Override
    @Transactional
    public void changeStateBefore(String folderPath, String fileName, StorageFileState recordedState) {
        repository.changeStateBefore(folderPath, fileName, recordedState.fileSize(), recordedState.contentTag(),
                recordedState.lastModified());
    }
}
