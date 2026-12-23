package com.ftpupdater.admin.user.adapter.out.persistence;

import com.ftpupdater.admin.user.application.port.out.UserChangePort;
import com.ftpupdater.admin.user.domain.UserChange;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * [출력 어댑터] 출력 포트(UserChangePort)를 JPA로 구현합니다.
 */
@Component
class UserChangePersistenceAdapter implements UserChangePort {

    private final UserChangeJpaRepository repository;

    UserChangePersistenceAdapter(UserChangeJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(UserChange change) {
        repository.save(new UserChangeJpaEntity(change));
    }

    @Override
    public List<UserChange> findLatest(long targetUserId, int size) {
        return toDomains(repository.findByTargetUserIdOrderByIdDesc(targetUserId, Limit.of(size)));
    }

    @Override
    public List<UserChange> findBefore(long targetUserId, long beforeId, int size) {
        return toDomains(repository.findByTargetUserIdAndIdLessThanOrderByIdDesc(targetUserId, beforeId, Limit.of(size)));
    }

    private static List<UserChange> toDomains(List<UserChangeJpaEntity> entities) {
        return entities.stream().map(UserChangeJpaEntity::toDomain).toList();
    }
}
