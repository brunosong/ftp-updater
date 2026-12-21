package com.ftpupdater.api.upload.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * DB 테이블(pending_upload)과 1:1로 맞춘 클래스. 직접 올리기에서 "올리는 중"인 요청입니다.
 * 표는 Flyway 의 V2__create_pending_upload.sql 이 만듭니다.
 */
@Entity
@Table(name = "pending_upload")
class PendingUploadJpaEntity {

    @Id
    @Column(length = 36)
    private String uploadId;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 500)
    private String folderPath;

    @Column(nullable = false, length = 255)
    private String fileName;

    @Column(nullable = false)
    private long fileSize;

    @Column(nullable = false)
    private Instant requestedAt;

    @Column(nullable = false)
    private Instant expiresAt;

    protected PendingUploadJpaEntity() {
        // JPA용 기본 생성자
    }

    PendingUploadJpaEntity(String uploadId, String username, String folderPath, String fileName, long fileSize,
                           Instant requestedAt, Instant expiresAt) {
        this.uploadId = uploadId;
        this.username = username;
        this.folderPath = folderPath;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.requestedAt = requestedAt;
        this.expiresAt = expiresAt;
    }

    String getUploadId() {
        return uploadId;
    }

    String getUsername() {
        return username;
    }

    String getFolderPath() {
        return folderPath;
    }

    String getFileName() {
        return fileName;
    }

    long getFileSize() {
        return fileSize;
    }

    Instant getRequestedAt() {
        return requestedAt;
    }

    Instant getExpiresAt() {
        return expiresAt;
    }
}
