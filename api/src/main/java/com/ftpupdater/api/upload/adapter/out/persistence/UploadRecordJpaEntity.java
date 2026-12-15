package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.upload.domain.UploadAction;
import com.ftpupdater.api.upload.domain.UploadStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * DB 테이블(upload_record)과 1:1로 맞춘 클래스.
 *
 * 인덱스(검색을 빠르게 하는 목차):
 *   - 폴더+파일이름 : "이 파일 전에 올라간 적 있나?"(덮어쓰기 판단), 파일 하나의 변경 이력
 *   - 사용자        : "이 사람이 올린 것"
 *   - 시작 시각     : "이 기간에 올라간 것"
 */
@Entity
@Table(name = "upload_record", indexes = {
        @Index(name = "idx_upload_record_folder_file", columnList = "folderPath, fileName"),
        @Index(name = "idx_upload_record_username", columnList = "username"),
        @Index(name = "idx_upload_record_started_at", columnList = "startedAt")
})
class UploadRecordJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 50)
    private String displayName;

    @Column(nullable = false, length = 255)
    private String fileName;

    @Column(nullable = false)
    private long fileSize;

    @Column(nullable = false, length = 64)
    private String fileHash;

    @Column(nullable = false, length = 500)
    private String folderPath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UploadAction action;

    @Column(length = 45) // IPv6 주소까지 들어가는 길이
    private String clientIp;

    @Column(length = 50)
    private String clientVersion;

    @Column(nullable = false)
    private Instant startedAt;

    private Instant finishedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UploadStatus status;

    @Column(length = 500)
    private String failReason;

    protected UploadRecordJpaEntity() {
        // JPA용 기본 생성자
    }

    UploadRecordJpaEntity(Long id, String username, String displayName,
                          String fileName, long fileSize, String fileHash, String folderPath,
                          UploadAction action, String clientIp, String clientVersion,
                          Instant startedAt, Instant finishedAt, UploadStatus status, String failReason) {
        this.id = id;
        this.username = username;
        this.displayName = displayName;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.fileHash = fileHash;
        this.folderPath = folderPath;
        this.action = action;
        this.clientIp = clientIp;
        this.clientVersion = clientVersion;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.status = status;
        this.failReason = failReason;
    }

    Long getId() { return id; }
    String getUsername() { return username; }
    String getDisplayName() { return displayName; }
    String getFileName() { return fileName; }
    long getFileSize() { return fileSize; }
    String getFileHash() { return fileHash; }
    String getFolderPath() { return folderPath; }
    UploadAction getAction() { return action; }
    String getClientIp() { return clientIp; }
    String getClientVersion() { return clientVersion; }
    Instant getStartedAt() { return startedAt; }
    Instant getFinishedAt() { return finishedAt; }
    UploadStatus getStatus() { return status; }
    String getFailReason() { return failReason; }
}
