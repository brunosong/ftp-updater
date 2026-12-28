package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.file.StorageFileState;
import com.ftpupdater.api.upload.domain.PendingFtpUpload;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Optional;

/**
 * DB 테이블(pending_ftp_upload)과 1:1로 맞춘 클래스. 앱이 업체 FTP 로 올리는 중인 요청입니다.
 * 표는 Flyway 의 V14__create_pending_ftp_upload.sql 이 만듭니다.
 */
@Entity
@Table(name = "pending_ftp_upload")
class PendingFtpUploadJpaEntity {

    @Id
    @Column(length = 36)
    private String uploadId;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 50)
    private String displayName;

    @Column(length = 45)
    private String clientIp;

    @Column(length = 50)
    private String clientVersion;

    @Column(nullable = false, length = 500)
    private String folderPath;

    @Column(nullable = false, length = 255)
    private String fileName;

    @Column(nullable = false)
    private long fileSize;

    private Long beforeSize; // 보내기 전에 파일이 없었으면 null (아래 둘도)

    @Column(length = 200)
    private String beforeTag;

    private Instant beforeModified;

    @Column(nullable = false)
    private Instant requestedAt;

    @Column(nullable = false)
    private Instant expiresAt;

    protected PendingFtpUploadJpaEntity() {
        // JPA용 기본 생성자
    }

    PendingFtpUploadJpaEntity(PendingFtpUpload pending) {
        this.uploadId = pending.uploadId();
        this.username = pending.username();
        this.displayName = pending.displayName();
        this.clientIp = pending.clientIp();
        this.clientVersion = pending.clientVersion();
        this.folderPath = pending.folderPath();
        this.fileName = pending.fileName();
        this.fileSize = pending.fileSize();
        if (pending.stateBefore().isPresent()) {
            StorageFileState before = pending.stateBefore().get();
            this.beforeSize = before.fileSize();
            this.beforeTag = before.contentTag();
            this.beforeModified = before.lastModified();
        }
        this.requestedAt = pending.requestedAt();
        this.expiresAt = pending.expiresAt();
    }

    PendingFtpUpload toDomain() {
        Optional<StorageFileState> stateBefore = Optional.empty();
        if (beforeSize != null) {
            stateBefore = Optional.of(new StorageFileState(beforeSize, beforeTag, beforeModified));
        }
        return new PendingFtpUpload(uploadId, username, displayName, clientIp, clientVersion, folderPath, fileName,
                fileSize, stateBefore, requestedAt, expiresAt);
    }
}
