package com.ftpupdater.api.upload.adapter.out.persistence;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

interface PendingFtpUploadJpaRepository extends JpaRepository<PendingFtpUploadJpaEntity, String> {

    /** 지우고, 지운 줄 수(1 또는 0)를 돌려줍니다. 동시에 두 요청이 와도 한쪽만 1 을 받습니다. */
    @Modifying
    @Query("delete from PendingFtpUploadJpaEntity p where p.uploadId = :uploadId")
    int deleteByUploadId(@Param("uploadId") String uploadId);

    /** 번호 순서로 나눠서 읽기 (기본키 인덱스를 탐) */
    List<PendingFtpUploadJpaEntity> findByUploadIdGreaterThanOrderByUploadId(String afterUploadId, Limit limit);

    @Modifying
    @Query("""
            update PendingFtpUploadJpaEntity p
            set p.beforeSize = :size, p.beforeTag = :tag, p.beforeModified = :modified
            where p.folderPath = :folderPath and p.fileName = :fileName""")
    void changeStateBefore(@Param("folderPath") String folderPath, @Param("fileName") String fileName,
                           @Param("size") long size, @Param("tag") String tag, @Param("modified") Instant modified);
}
