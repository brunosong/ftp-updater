package com.ftpupdater.api.record.adapter.out.persistence;

import com.ftpupdater.api.common.request.UploadMode;
import com.ftpupdater.api.record.FileAction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * DB 테이블(file_record)과 1:1로 맞춘 클래스. 올리기·내려받기·삭제·옮기기 기록입니다.
 *
 * 표는 JPA 가 만들지 않고 Flyway SQL(db/migration/V1__create_tables.sql)이 만듭니다.
 *   - 기록 시각(recorded_at) 기준 월 단위 파티션
 *   - 인덱스도 그 SQL 에 있습니다
 *
 * DB 의 기본키는 (id, recorded_at) 이지만(파티션 규칙), id 만으로도 겹치지 않아서 JPA 에는 id 만 알려줍니다.
 */
@Entity
@Table(name = "file_record")
class FileRecordJpaEntity {

    /**
     * 번호는 DB 시퀀스(file_record_id_seq)에서 50개씩 받아 와서 씁니다.
     * (기록을 여러 줄 저장할 때 줄마다 DB 에 번호를 묻지 않으려고. SQL 의 INCREMENT BY 50 과 같아야 함)
     */
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "file_record_id")
    @SequenceGenerator(name = "file_record_id", sequenceName = "file_record_id_seq", allocationSize = 50)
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

    /** 올리기만: 어느 접속으로 올렸는지 (다른 작업과 옛 기록은 비어 있음) */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private UploadMode uploadMode;

    protected FileRecordJpaEntity() {
        // JPA용 기본 생성자
    }

    FileRecordJpaEntity(String username, String displayName, FileAction action,
                        String folderPath, String fileName, long fileSize,
                        String clientIp, String clientVersion, Instant recordedAt,
                        String fromFolderPath, String moveId, UploadMode uploadMode) {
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
        this.uploadMode = uploadMode;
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
    UploadMode getUploadMode() { return uploadMode; }
}
