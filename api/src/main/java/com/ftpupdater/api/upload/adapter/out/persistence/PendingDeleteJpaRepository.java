package com.ftpupdater.api.upload.adapter.out.persistence;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

interface PendingDeleteJpaRepository extends JpaRepository<PendingDeleteJpaEntity, String> {

    /** DELETE 한 번으로 지우고 지운 줄 수(1 또는 0)를 돌려줍니다. 동시에 두 번 와도 한쪽만 1 을 받습니다. */
    @Modifying
    @Query("delete from PendingDeleteJpaEntity p where p.deleteId = :deleteId")
    int deleteByDeleteId(@Param("deleteId") String deleteId);

    /** 오래된 순으로 limit 개. (requested_at 인덱스를 탐) */
    List<PendingDeleteJpaEntity> findByRequestedAtLessThanOrderByRequestedAt(Instant time, Limit limit);
}
