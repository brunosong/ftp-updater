package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.upload.domain.ScanKind;
import com.ftpupdater.api.upload.domain.ScanPhase;
import com.ftpupdater.api.upload.domain.ScanStatus;
import com.ftpupdater.api.upload.domain.StorageScan;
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
 * DB 테이블(storage_scan)과 1:1로 맞춘 클래스. 저장소 점검 작업 하나입니다.
 * 표는 Flyway 의 V3__create_storage_scan.sql 이 만듭니다.
 */
@Entity
@Table(name = "storage_scan")
class StorageScanJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ScanKind kind;

    @Column(length = 500)
    private String folderPath;

    @Column(nullable = false, length = 50)
    private String startedBy;

    @Column(nullable = false)
    private Instant startedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ScanStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ScanPhase phase;

    private Instant finishedAt;

    @Column(length = 1100)
    private String storagePosition;

    @Column(length = 500)
    private String listFolderPath;

    @Column(length = 255)
    private String listAfterName;

    @Column(nullable = false)
    private long scannedCount;

    @Column(nullable = false)
    private long importedCount;

    @Column(nullable = false)
    private long mismatchCount;

    @Column(nullable = false)
    private int failureCount;

    @Column(length = 1000)
    private String lastError;

    protected StorageScanJpaEntity() {
    }

    /** 새 작업 */
    StorageScanJpaEntity(StorageScan scan) {
        this.kind = scan.kind();
        this.folderPath = scan.folderPath();
        this.startedBy = scan.startedBy();
        this.startedAt = scan.startedAt();
        copyProgressFrom(scan);
    }

    /** 진행 상황(상태, 어디까지, 몇 개)을 도메인에서 옮겨 적습니다. */
    void copyProgressFrom(StorageScan scan) {
        this.status = scan.status();
        this.phase = scan.phase();
        this.finishedAt = scan.finishedAt();
        this.storagePosition = scan.storagePosition();
        this.listFolderPath = scan.listFolderPath();
        this.listAfterName = scan.listAfterName();
        this.scannedCount = scan.scannedCount();
        this.importedCount = scan.importedCount();
        this.mismatchCount = scan.mismatchCount();
        this.failureCount = scan.failureCount();
        this.lastError = scan.lastError();
    }

    StorageScan toDomain() {
        return new StorageScan(id, kind, folderPath, startedBy, startedAt, status, phase, finishedAt,
                storagePosition, listFolderPath, listAfterName,
                scannedCount, importedCount, mismatchCount, failureCount, lastError);
    }
}
