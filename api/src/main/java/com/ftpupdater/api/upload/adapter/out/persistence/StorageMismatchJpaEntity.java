package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.upload.domain.MismatchKind;
import com.ftpupdater.api.upload.domain.StorageMismatch;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * DB 테이블(storage_mismatch)과 1:1로 맞춘 클래스. 저장소 점검에서 찾은 어긋난 곳 하나입니다.
 * 표는 Flyway 의 V3__create_storage_scan.sql 이 만듭니다.
 */
@Entity
@Table(name = "storage_mismatch")
class StorageMismatchJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private long scanId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MismatchKind kind;

    @Column(length = 500)
    private String folderPath;

    @Column(nullable = false, length = 1100)
    private String fileName;

    private Long storageSize;

    private Long listSize;

    @Column(nullable = false)
    private Instant foundAt;

    protected StorageMismatchJpaEntity() {
    }

    StorageMismatchJpaEntity(StorageMismatch mismatch) {
        this.scanId = mismatch.scanId();
        this.kind = mismatch.kind();
        this.folderPath = mismatch.folderPath();
        this.fileName = mismatch.fileName();
        this.storageSize = mismatch.storageSize();
        this.listSize = mismatch.listSize();
        this.foundAt = mismatch.foundAt();
    }

    StorageMismatch toDomain() {
        return new StorageMismatch(id, scanId, kind, folderPath, fileName, storageSize, listSize, foundAt);
    }
}
