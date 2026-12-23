package com.ftpupdater.admin.user.adapter.out.persistence;

import com.ftpupdater.admin.user.application.port.out.LoadUserAccountPort;
import com.ftpupdater.admin.user.application.port.out.SaveUserAccountPort;
import com.ftpupdater.admin.user.domain.UserAccount;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * [출력 어댑터] 출력 포트(LoadUserAccountPort, SaveUserAccountPort)를 JPA로 구현합니다.
 */
@Component
class UserAccountPersistenceAdapter implements LoadUserAccountPort, SaveUserAccountPort {

    private final UserAccountJpaRepository repository;

    UserAccountPersistenceAdapter(UserAccountJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<UserAccount> findById(long userId) {
        return repository.findById(userId).map(UserAccountJpaEntity::toDomain);
    }

    @Override
    public Optional<UserAccount> findByUsername(String username) {
        return repository.findByUsername(username).map(UserAccountJpaEntity::toDomain);
    }

    @Override
    public List<UserAccount> findPageFrom(String fromUsername, int size) {
        return toDomains(repository.findByUsernameGreaterThanEqualOrderByUsernameAsc(fromUsername, Limit.of(size)));
    }

    @Override
    public boolean insertIfAbsent(String username, String passwordHash, String displayName, boolean admin,
                                  Instant createdAt) {
        return repository.insertIfAbsent(username, passwordHash, displayName, admin, createdAt) == 1;
    }

    @Override
    public boolean changeEnabled(long userId, boolean enabled) {
        return repository.changeEnabled(userId, enabled) == 1;
    }

    @Override
    public boolean changeAdmin(long userId, boolean admin) {
        return repository.changeAdmin(userId, admin) == 1;
    }

    @Override
    public void changePassword(long userId, String passwordHash) {
        repository.changePassword(userId, passwordHash);
    }

    @Override
    public List<UserAccount> findFirstPage(int size) {
        return toDomains(repository.findAllByOrderByUsernameAsc(Limit.of(size)));
    }

    @Override
    public List<UserAccount> findNextPage(String afterUsername, int size) {
        return toDomains(repository.findByUsernameGreaterThanOrderByUsernameAsc(afterUsername, Limit.of(size)));
    }

    private static List<UserAccount> toDomains(List<UserAccountJpaEntity> entities) {
        return entities.stream().map(UserAccountJpaEntity::toDomain).toList();
    }
}
