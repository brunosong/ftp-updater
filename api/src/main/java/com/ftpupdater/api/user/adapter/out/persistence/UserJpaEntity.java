package com.ftpupdater.api.user.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * DB 테이블(app_user)과 1:1로 맞춘 클래스.
 * 도메인(User)과 분리해 두면, DB 구조가 바뀌어도 도메인 코드는 그대로 둘 수 있습니다.
 * IdP 의 고유번호 칸(idp_issuer, idp_subject)은 여기 없습니다. UserJpaRepository 의 SQL 에서만 씁니다.
 */
@Entity
@Table(name = "app_user")
class UserJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    /** IdP 로 들어온 사람은 비어 있습니다. */
    @Column(length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 50)
    private String displayName;

    @Column(nullable = false)
    private boolean enabled;

    /** 관리자인지. 이 칸이 없던 DB에 새로 생길 때 기존 사용자는 false(일반 사용자)가 됩니다. */
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean admin;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant lastLoginAt;

    /** 로그인 번호. 관리자 서버가 비활성화·비밀번호 초기화를 할 때 1 올립니다. */
    @Column(nullable = false)
    private int loginVersion;

    protected UserJpaEntity() {
        // JPA용 기본 생성자
    }

    UserJpaEntity(Long id, String username, String passwordHash, String displayName,
                  boolean enabled, boolean admin, Instant createdAt, Instant lastLoginAt, int loginVersion) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.enabled = enabled;
        this.admin = admin;
        this.createdAt = createdAt;
        this.lastLoginAt = lastLoginAt;
        this.loginVersion = loginVersion;
    }

    Long getId() { return id; }
    String getUsername() { return username; }
    String getPasswordHash() { return passwordHash; }
    String getDisplayName() { return displayName; }
    boolean isEnabled() { return enabled; }
    boolean isAdmin() { return admin; }
    Instant getCreatedAt() { return createdAt; }
    Instant getLastLoginAt() { return lastLoginAt; }
    int getLoginVersion() { return loginVersion; }
}
