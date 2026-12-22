package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.upload.application.port.out.PendingDeletePort;
import com.ftpupdater.api.upload.domain.PendingDelete;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * [출력 어댑터] 지우는 중 요청 포트(PendingDeletePort)를 JPA로 구현합니다.
 */
@Component
class PendingDeletePersistenceAdapter implements PendingDeletePort {

    private final PendingDeleteJpaRepository repository;

    PendingDeletePersistenceAdapter(PendingDeleteJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(PendingDelete pendingDelete) {
        repository.save(new PendingDeleteJpaEntity(pendingDelete));
    }

    @Override
    @Transactional
    public boolean remove(String deleteId) {
        return repository.deleteByDeleteId(deleteId) == 1;
    }

    @Override
    public List<PendingDelete> findRequestedBefore(Instant time, int limit) {
        List<PendingDelete> found = new ArrayList<>();
        for (PendingDeleteJpaEntity entity
                : repository.findByRequestedAtLessThanOrderByRequestedAt(time, Limit.of(limit))) {
            found.add(entity.toDomain());
        }
        return found;
    }
}
