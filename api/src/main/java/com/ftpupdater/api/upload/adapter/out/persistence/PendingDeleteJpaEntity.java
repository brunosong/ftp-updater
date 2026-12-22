package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.upload.domain.PendingDelete;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * DB 테이블(pending_delete)과 1:1로 맞춘 클래스. "지우는 중"인 요청입니다.
 * 표는 Flyway 의 V5__create_pending_delete.sql 이 만듭니다.
 */
@Entity
@Table(name = "pending_delete")
class PendingDeleteJpaEntity {

    @Id
    @Column(length = 36)
    private String deleteId;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 50)
    private String displayName;

    @Column(nullable = false, length = 500)
    private String folderPath;

    @Column(nullable = false, length = 255)
    private String fileName;

    @Column(nullable = false)
    private long fileSize;

    @Column(length = 45)
    private String clientIp;

    @Column(length = 50)
    private String clientVersion;

    @Column(nullable = false)
    private Instant requestedAt;

    protected PendingDeleteJpaEntity() {
        // JPA용 기본 생성자
    }

    PendingDeleteJpaEntity(PendingDelete pending) {
        this.deleteId = pending.deleteId();
        this.username = pending.username();
        this.displayName = pending.displayName();
        this.folderPath = pending.folderPath();
        this.fileName = pending.fileName();
        this.fileSize = pending.fileSize();
        this.clientIp = pending.clientIp();
        this.clientVersion = pending.clientVersion();
        this.requestedAt = pending.requestedAt();
    }

    PendingDelete toDomain() {
        return new PendingDelete(deleteId, username, displayName, folderPath, fileName, fileSize,
                clientIp, clientVersion, requestedAt);
    }
}
