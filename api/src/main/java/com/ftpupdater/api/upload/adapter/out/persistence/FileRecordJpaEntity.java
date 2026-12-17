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
 * DB 테이블(file_record)과 1:1로 맞춘 클래스. 올리기·내려받기·삭제·옮기기 기록입니다.
 *
 * 인덱스(검색을 빠르게 하는 목차):
 *   - 폴더+파일이름 : 파일 하나의 기록
 *   - 사용자        : "이 사람이 한 것"
 *   - 기록 시각     : "이 기간에 한 것"
 *   - 작업 번호     : "한 번에 옮긴 파일들"
 */
@Entity
@Table(name = "file_record", indexes = {
        @Index(name = "idx_file_record_folder_file", columnList = "folderPath, fileName"),
        @Index(name = "idx_file_record_username", columnList = "username"),
        @Index(name = "idx_file_record_recorded_at", columnList = "recordedAt"),
        @Index(name = "idx_file_record_move_id", columnList = "moveId")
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

    /** 옮기기만: 원래 있던 폴더 (다른 작업은 비어 있음) */
    @Column(length = 500)
    private String fromFolderPath;

    /** 옮기기만: 한 번에 옮긴 파일들이 같이 가지는 작업 번호 (다른 작업은 비어 있음) */
    @Column(length = 36)
    private String moveId;

    protected FileRecordJpaEntity() {
        // JPA용 기본 생성자
    }

    FileRecordJpaEntity(String username, String displayName, FileAction action,
                        String folderPath, String fileName, long fileSize,
                        String clientIp, String clientVersion, Instant recordedAt,
                        String fromFolderPath, String moveId) {
        this.username = username;
        this.displayName = displayName;
        this.action = action;
        this.folderPath = folderPath;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.clientIp = clientIp;
        this.clientVersion = clientVersion;
        this.recordedAt = recordedAt;
        this.fromFolderPath = fromFolderPath;
        this.moveId = moveId;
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
    String getFromFolderPath() { return fromFolderPath; }
    String getMoveId() { return moveId; }
}
