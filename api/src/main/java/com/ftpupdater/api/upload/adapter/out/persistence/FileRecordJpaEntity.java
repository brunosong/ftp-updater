package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.upload.domain.FileAction;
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
 * DB 테이블(file_record)과 1:1로 맞춘 클래스. 올리기·내려받기·삭제 기록입니다.
 *
 * 인덱스(검색을 빠르게 하는 목차):
 *   - 폴더+파일이름 : 파일 하나의 기록
 *   - 사용자        : "이 사람이 한 것"
 *   - 기록 시각     : "이 기간에 한 것"
 */
@Entity
@Table(name = "file_record", indexes = {
        @Index(name = "idx_file_record_folder_file", columnList = "folderPath, fileName"),
        @Index(name = "idx_file_record_username", columnList = "username"),
        @Index(name = "idx_file_record_recorded_at", columnList = "recordedAt")
})
class FileRecordJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 50)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FileAction action;

    @Column(nullable = false, length = 500)
    private String folderPath;

    @Column(nullable = false, length = 255)
    private String fileName;

    @Column(nullable = false)
    private long fileSize;

    @Column(length = 45) // IPv6 주소까지 들어가는 길이
    private String clientIp;

    @Column(length = 50)
    private String clientVersion;

    @Column(nullable = false)
    private Instant recordedAt;

    protected FileRecordJpaEntity() {
        // JPA용 기본 생성자
    }

    FileRecordJpaEntity(String username, String displayName, FileAction action,
                        String folderPath, String fileName, long fileSize,
                        String clientIp, String clientVersion, Instant recordedAt) {
        this.username = username;
        this.displayName = displayName;
        this.action = action;
        this.folderPath = folderPath;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.clientIp = clientIp;
        this.clientVersion = clientVersion;
        this.recordedAt = recordedAt;
    }

    Long getId() { return id; }
    String getUsername() { return username; }
    String getDisplayName() { return displayName; }
    FileAction getAction() { return action; }
    String getFolderPath() { return folderPath; }
    String getFileName() { return fileName; }
    long getFileSize() { return fileSize; }
    String getClientIp() { return clientIp; }
    String getClientVersion() { return clientVersion; }
    Instant getRecordedAt() { return recordedAt; }
}
