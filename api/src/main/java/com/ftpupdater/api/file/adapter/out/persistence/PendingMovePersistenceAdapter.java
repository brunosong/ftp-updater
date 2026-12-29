package com.ftpupdater.api.file.adapter.out.persistence;

import com.ftpupdater.api.file.application.port.out.PendingMovePort;
import com.ftpupdater.api.file.domain.PendingMove;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * [출력 어댑터] 옮기는 중 요청 포트(PendingMovePort)를 JPA로 구현합니다.
 */
@Component
class PendingMovePersistenceAdapter implements PendingMovePort {

    private final PendingMoveJpaRepository repository;

    PendingMovePersistenceAdapter(PendingMoveJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(PendingMove pendingMove) {
        repository.save(new PendingMoveJpaEntity(pendingMove));
    }

    @Override
    @Transactional
    public boolean remove(String moveId) {
        return repository.deleteByMoveId(moveId) == 1;
    }

    @Override
    public List<PendingMove> findRequestedBefore(Instant time, int limit) {
        List<PendingMove> found = new ArrayList<>();
        for (PendingMoveJpaEntity entity
                : repository.findByRequestedAtLessThanOrderByRequestedAt(time, Limit.of(limit))) {
            found.add(entity.toDomain());
        }
        return found;
    }
}
