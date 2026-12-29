package com.ftpupdater.api.file.adapter.out.persistence;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

interface PendingMoveJpaRepository extends JpaRepository<PendingMoveJpaEntity, String> {

    /** DELETE 한 번으로 지우고 지운 줄 수(1 또는 0)를 돌려줍니다. 동시에 두 번 와도 한쪽만 1 을 받습니다. */
    @Modifying
    @Query("delete from PendingMoveJpaEntity p where p.moveId = :moveId")
    int deleteByMoveId(@Param("moveId") String moveId);

    /** 오래된 순으로 limit 개. (requested_at 인덱스를 탐) */
    List<PendingMoveJpaEntity> findByRequestedAtLessThanOrderByRequestedAt(Instant time, Limit limit);
}
