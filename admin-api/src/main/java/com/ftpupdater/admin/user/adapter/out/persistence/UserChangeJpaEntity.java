package com.ftpupdater.admin.user.adapter.out.persistence;

import com.ftpupdater.admin.user.domain.UserChange;
import com.ftpupdater.admin.user.domain.UserChangeAction;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

/**
 * DB 테이블(user_change_record) 한 줄. 넣기만 하고 바꾸지 않습니다. (@Immutable)
 */
@Entity
@Immutable
@Table(name = "user_change_record")
class UserChangeJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Instant changedAt;
    private String changedByUsername;
    private String changedByName;
    private String clientIp;
    @Enumerated(EnumType.STRING)
    private UserChangeAction action;
    private Long targetUserId;
    private String targetUsername;
    private String targetName;

    protected UserChangeJpaEntity() {
        // JPA용 기본 생성자
    }

    UserChangeJpaEntity(UserChange change) {
        this.changedAt = change.changedAt();
        this.changedByUsername = change.changedByUsername();
        this.changedByName = change.changedByName();
        this.clientIp = change.clientIp();
        this.action = change.action();
        this.targetUserId = change.targetUserId();
        this.targetUsername = change.targetUsername();
        this.targetName = change.targetName();
    }

    UserChange toDomain() {
        return new UserChange(id, changedAt, changedByUsername, changedByName, clientIp,
                action, targetUserId, targetUsername, targetName);
    }
}
