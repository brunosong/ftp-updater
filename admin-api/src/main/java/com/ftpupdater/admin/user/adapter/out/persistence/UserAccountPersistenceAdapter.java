package com.ftpupdater.admin.user.adapter.out.persistence;

import com.ftpupdater.admin.user.application.port.out.LoadUserAccountPort;
import com.ftpupdater.admin.user.domain.UserAccount;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * [출력 어댑터] 출력 포트(LoadUserAccountPort)를 JPA로 구현합니다.
 */
@Component
class UserAccountPersistenceAdapter implements LoadUserAccountPort {

    private final UserAccountJpaRepository repository;

    UserAccountPersistenceAdapter(UserAccountJpaRepository repository) {
        this.repository = repository;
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
