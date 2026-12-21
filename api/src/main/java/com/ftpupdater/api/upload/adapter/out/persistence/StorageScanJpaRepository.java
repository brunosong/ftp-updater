package com.ftpupdater.api.upload.adapter.out.persistence;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

interface StorageScanJpaRepository extends JpaRepository<StorageScanJpaEntity, Long> {

    /**
     * 끝나지 않은 작업의 번호. 폴더 작업을 먼저, 그다음 오래된 순.
     * 폴더 하나는 금방 끝나는데, 하루 넘게 걸리는 전체 작업 뒤에서 기다리지 않게 앞에 둡니다.
     */
    @Query("""
            select s.id from StorageScanJpaEntity s
            where s.status in (com.ftpupdater.api.upload.domain.ScanStatus.WAITING,
                               com.ftpupdater.api.upload.domain.ScanStatus.RUNNING)
            order by case when s.folderPath is null then 1 else 0 end, s.id
            """)
    List<Long> findUnfinishedIds(Limit limit);

    /**
     * 끝나지 않은 작업이면 잠가서 가져옵니다. 다른 서버가 잠갔으면 기다리지 않고 빈 값.
     * SKIP LOCKED 는 JPA 문법에 없어서 SQL 로 씁니다.
     */
    @NativeQuery("""
            select * from storage_scan
            where id = :id and status in ('WAITING', 'RUNNING')
            for update skip locked
            """)
    Optional<StorageScanJpaEntity> lockIfUnfinished(@Param("id") long id);

    /** 이 시각보다 먼저 시작한 작업 중 가장 최근 것의 번호 */
    @Query("select max(s.id) from StorageScanJpaEntity s where s.startedAt < :time")
    Optional<Long> findNewestIdStartedBefore(@Param("time") Instant time);

    List<StorageScanJpaEntity> findAllByOrderByIdDesc(Limit limit);
}
