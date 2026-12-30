package com.ftpupdater.api.user.adapter.out.persistence;

import com.ftpupdater.api.user.IdpUser;
import com.ftpupdater.api.user.application.port.out.IdpUserPort;
import com.ftpupdater.api.user.application.port.out.LoadUserPort;
import com.ftpupdater.api.user.application.port.out.SaveUserPort;
import com.ftpupdater.api.user.domain.User;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

/**
 * [출력 어댑터] 출력 포트(LoadUserPort, SaveUserPort, IdpUserPort)를 JPA로 구현합니다.
 * 도메인 User ↔ DB용 UserJpaEntity 를 서로 바꿔주는 일도 여기서 합니다.
 */
@Component
class UserPersistenceAdapter implements LoadUserPort, SaveUserPort, IdpUserPort {

    private final UserJpaRepository repository;

    UserPersistenceAdapter(UserJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return repository.findByUsername(username).map(UserPersistenceAdapter::toDomain);
    }

    @Override
    public long countUsers() {
        return repository.count();
    }

    @Override
    public boolean existsActiveAdmin() {
        return repository.existsByAdminTrueAndEnabledTrue();
    }

    @Override
    public User save(User user) {
        return toDomain(repository.save(toEntity(user)));
    }

    @Override
    public void saveLastLogin(Long userId, Instant at) {
        repository.updateLastLoginAt(userId, at);
    }

    @Override
    public Optional<User> findByIdpUser(IdpUser idpUser) {
        return repository.findByIdp(idpUser.issuer(), idpUser.subject()).map(UserPersistenceAdapter::toDomain);
    }

    @Override
    public void insertIfAbsent(IdpUser idpUser, String username, String displayName, boolean admin, Instant createdAt) {
        repository.insertIdpUserIfAbsent(idpUser.issuer(), idpUser.subject(), username, displayName, admin, createdAt);
    }

    @Override
    public void saveLogin(Long userId, String displayName, Instant at) {
        repository.updateLogin(userId, displayName, at);
    }

    private static User toDomain(UserJpaEntity e) {
        return User.restore(e.getId(), e.getUsername(), e.getPasswordHash(), e.getDisplayName(),
                e.isEnabled(), e.isAdmin(), e.getCreatedAt(), e.getLastLoginAt(), e.getLoginVersion());
    }

    private static UserJpaEntity toEntity(User u) {
        return new UserJpaEntity(u.getId(), u.getUsername(), u.getPasswordHash(), u.getDisplayName(),
                u.isEnabled(), u.isAdmin(), u.getCreatedAt(), u.getLastLoginAt(), u.getLoginVersion());
    }
}
