package com.ftpupdater.api.upload.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/**
 * DB 테이블(stored_file)과 1:1로 맞춘 클래스. 저장소에 실제로 있는 파일 목록입니다.
 *
 * (폴더, 파일 이름)은 겹치지 않습니다(UNIQUE). 이 제약이 만드는 인덱스 덕분에
 * "이 폴더의 파일을 이름순으로 200개" 가 파일이 천만 건이어도 빠릅니다. (키셋 페이징)
 */
@Entity
@Table(name = "stored_file", uniqueConstraints = {
        @UniqueConstraint(name = "uk_stored_file_folder_name", columnNames = {"folderPath", "fileName"})
})
class StoredFileJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String folderPath;

    @Column(nullable = false, length = 255)
    private String fileName;

    @Column(nullable = false)
    private long fileSize;

    @Column(nullable = false)
    private Instant modifiedAt;

    private Long lastUploadId;

    @Column(length = 50)
    private String uploadedBy;

    protected StoredFileJpaEntity() {
        // JPA용 기본 생성자
    }

    StoredFileJpaEntity(String folderPath, String fileName) {
        this.folderPath = folderPath;
        this.fileName = fileName;
    }

    /** 크기, 수정 시각, 올린 사람을 바꿉니다. */
    void update(long fileSize, Instant modifiedAt, Long lastUploadId, String uploadedBy) {
        this.fileSize = fileSize;
        this.modifiedAt = modifiedAt;
        this.lastUploadId = lastUploadId;
        this.uploadedBy = uploadedBy;
    }

    String getFolderPath() { return folderPath; }
    String getFileName() { return fileName; }
    long getFileSize() { return fileSize; }
    Instant getModifiedAt() { return modifiedAt; }
    Long getLastUploadId() { return lastUploadId; }
    String getUploadedBy() { return uploadedBy; }
}
