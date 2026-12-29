package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.record.FileAction;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

interface PendingUploadJpaRepository extends JpaRepository<PendingUploadJpaEntity, String> {

    /**
     * 지우고, 지운 줄 수를 돌려줍니다. (1 또는 0)
     * 읽고 나서 지우는 방식(deleteById)이 아니라 DELETE 한 번이라서, 동시에 두 요청이 와도 한쪽만 1 을 받습니다.
     */
    @Modifying
    @Query("delete from PendingUploadJpaEntity p where p.uploadId = :uploadId")
    int deleteByUploadId(@Param("uploadId") String uploadId);

    /** 앱이 올리는 중인 요청 하나 (마무리 중인 것은 빼고) */
    Optional<PendingUploadJpaEntity> findByUploadIdAndFinishingAtIsNull(String uploadId);

    /**
     * "마무리 중"으로 바꾸고, 바꾼 줄 수를 돌려줍니다. (1 또는 0)
     * UPDATE 한 번이라서, 동시에 두 요청이 와도 한쪽만 1 을 받습니다.
     */
    @Modifying
    @Query("update PendingUploadJpaEntity p set p.finishingAt = :finishingAt, p.displayName = :displayName,"
            + " p.clientIp = :clientIp, p.clientVersion = :clientVersion, p.action = :action"
            + " where p.uploadId = :uploadId and p.finishingAt is null")
    int startFinishing(@Param("uploadId") String uploadId, @Param("finishingAt") Instant finishingAt,
                       @Param("displayName") String displayName, @Param("clientIp") String clientIp,
                       @Param("clientVersion") String clientVersion, @Param("action") FileAction action);

    /** 올리는 중인데 기한이 지난 것을 오래된 순으로 limit 개. (expires_at 인덱스를 탐) */
    List<PendingUploadJpaEntity> findByFinishingAtIsNullAndExpiresAtLessThanOrderByExpiresAt(Instant now, Limit limit);

    /** 마무리를 시작한 지 오래된 순으로 limit 개. (finishing_at 인덱스를 탐) */
    List<PendingUploadJpaEntity> findByFinishingAtLessThanOrderByFinishingAt(Instant time, Limit limit);
}
