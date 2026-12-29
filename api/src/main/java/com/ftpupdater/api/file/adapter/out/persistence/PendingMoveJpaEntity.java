package com.ftpupdater.api.file.adapter.out.persistence;

import com.ftpupdater.api.file.domain.PendingMove;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * DB 테이블(pending_move)과 1:1로 맞춘 클래스. "옮기는 중"인 요청입니다.
 * 표는 Flyway 의 V16__create_pending_move.sql 이 만듭니다.
 */
@Entity
@Table(name = "pending_move")
class PendingMoveJpaEntity {

    @Id
    @Column(length = 36)
    private String moveId;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 50)
    private String displayName;

    @Column(name = "is_folder", nullable = false)
    private boolean folder;

    @Column(nullable = false, length = 500)
    private String folderPath;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false, length = 500)
    private String targetFolderPath;

    @Column(nullable = false)
    private long fileSize;

    @Column(length = 45)
    private String clientIp;

    @Column(length = 50)
    private String clientVersion;

    @Column(nullable = false)
    private Instant requestedAt;

    protected PendingMoveJpaEntity() {
        // JPA용 기본 생성자
    }

    PendingMoveJpaEntity(PendingMove pending) {
        this.moveId = pending.moveId();
        this.username = pending.username();
        this.displayName = pending.displayName();
        this.folder = pending.isFolder();
        this.folderPath = pending.folderPath();
        this.name = pending.name();
        this.targetFolderPath = pending.targetFolderPath();
        this.fileSize = pending.fileSize();
        this.clientIp = pending.clientIp();
        this.clientVersion = pending.clientVersion();
        this.requestedAt = pending.requestedAt();
    }

    PendingMove toDomain() {
        return new PendingMove(moveId, username, displayName, folder, folderPath, name, targetFolderPath, fileSize,
                clientIp, clientVersion, requestedAt);
    }
}
