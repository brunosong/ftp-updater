package com.ftpupdater.api.upload.adapter.out.persistence;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;

import org.springframework.data.repository.query.Param;

import java.util.List;

interface StorageMismatchJpaRepository extends JpaRepository<StorageMismatchJpaEntity, Long> {

    /** 이 작업에서 찾은 것, 번호순: 첫 쪽 / 이 번호 다음부터 (키셋 페이징, (scan_id, id) 인덱스를 탐) */
    List<StorageMismatchJpaEntity> findByScanIdOrderById(long scanId, Limit limit);

    List<StorageMismatchJpaEntity> findByScanIdAndIdGreaterThanOrderById(long scanId, long afterId, Limit limit);

    /** 작업 번호가 scanId 이하인 것을 limit 개 지웁니다. (DELETE 에는 LIMIT 이 없어서 번호를 골라 지움) */
    @Modifying
    @NativeQuery("""
            delete from storage_mismatch
            where id in (select id from storage_mismatch where scan_id <= :scanId limit :limit)
            """)
    int deleteForScansUpTo(@Param("scanId") long scanId, @Param("limit") int limit);
}
