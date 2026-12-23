package com.ftpupdater.admin.user.adapter.out.persistence;

import com.ftpupdater.admin.user.domain.UserAccount;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

/**
 * DB 테이블(app_user)을 읽기만 하는 클래스. (@Immutable: 값을 바꿔도 DB 에 저장되지 않음)
 * 표는 api 서버의 Flyway SQL 이 만듭니다. 비밀번호 해시 칸(password_hash)은 일부러 넣지 않았습니다.
 * 계정을 바꾸는 일은 UserAccountJpaRepository 의 UPDATE 문이 필요한 칸만 합니다.
 */
@Entity
@Immutable
@Table(name = "app_user")
class UserAccountJpaEntity {

    @Id
    private Long id;
    private String username;
    private String displayName;
    private boolean enabled;
    private boolean admin;
    private Instant createdAt;
    private Instant lastLoginAt;
    private int loginVersion;

    protected UserAccountJpaEntity() {
        // JPA용 기본 생성자
    }

    UserAccount toDomain() {
        return new UserAccount(id, username, displayName, enabled, admin, createdAt, lastLoginAt, loginVersion);
    }
}
