package com.ftpupdater.api.user.domain;

import java.time.Instant;

/**
 * [도메인] 사용자.
 * 스프링, JPA, DB를 전혀 모르는 순수한 자바 클래스입니다. 업무 규칙만 담습니다.
 * (DB에 저장하는 모양은 adapter/out/persistence/UserJpaEntity 가 따로 담당합니다)
 */
public class User {

    private final Long id;
    private final String username;
    private final String passwordHash;
    private final String displayName;
    private final boolean enabled;
    private final Instant createdAt;
    private Instant lastLoginAt;

    private User(Long id, String username, String passwordHash, String displayName,
                 boolean enabled, Instant createdAt, Instant lastLoginAt) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.enabled = enabled;
        this.createdAt = createdAt;
        this.lastLoginAt = lastLoginAt;
    }

    /** 새 사용자를 만듭니다. (아직 저장 전이라 id 는 없습니다) */
    public static User create(String username, String passwordHash, String displayName, Instant now) {
        return new User(null, username, passwordHash, displayName, true, now, null);
    }

    /** DB에서 읽어온 값으로 사용자를 다시 만듭니다. */
    public static User restore(Long id, String username, String passwordHash, String displayName,
                               boolean enabled, Instant createdAt, Instant lastLoginAt) {
        return new User(id, username, passwordHash, displayName, enabled, createdAt, lastLoginAt);
    }

    /** 업무 규칙: 비활성 계정은 로그인할 수 없습니다. */
    public boolean canLogIn() {
        return enabled;
    }

    public void recordLogin(Instant at) {
        this.lastLoginAt = at;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getDisplayName() { return displayName; }
    public boolean isEnabled() { return enabled; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getLastLoginAt() { return lastLoginAt; }
}
