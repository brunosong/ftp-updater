package com.ftpupdater.api.upload.adapter.out.persistence;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

interface PendingUploadJpaRepository extends JpaRepository<PendingUploadJpaEntity, String> {

    /**
     * 지우고, 지운 줄 수를 돌려줍니다. (1 또는 0)
     * 읽고 나서 지우는 방식(deleteById)이 아니라 DELETE 한 번이라서, 동시에 두 요청이 와도 한쪽만 1 을 받습니다.
     */
    @Modifying
    @Query("delete from PendingUploadJpaEntity p where p.uploadId = :uploadId")
    int deleteByUploadId(@Param("uploadId") String uploadId);

    /** 기한이 지난 것을 오래된 순으로 limit 개. (expires_at 인덱스를 탐) */
    List<PendingUploadJpaEntity> findByExpiresAtLessThanOrderByExpiresAt(Instant now, Limit limit);
}
