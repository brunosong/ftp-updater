package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.domain.StorageScan;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * [출력 포트] 저장소 점검 작업(DB 의 storage_scan) 저장·읽기.
 */
public interface StorageScanPort {

    /**
     * 새 작업을 저장하고 번호를 붙여서 돌려줍니다.
     * 같은 범위(저장소 전체 / 같은 폴더)에 끝나지 않은 작업이 이미 있으면 저장하지 않고 빈 값.
     * (DB 의 UNIQUE 인덱스가 지켜 줌. 서버가 여러 대여도)
     */
    Optional<StorageScan> saveNewIfNoneUnfinished(StorageScan scan);

    /** 진행 상황을 저장합니다. (이미 번호가 있는 작업) */
    void update(StorageScan scan);

    Optional<StorageScan> find(long scanId);

    /** 끝나지 않은(WAITING, RUNNING) 작업 중 다음에 진행할 것의 번호 (폴더 작업 먼저, 그다음 오래된 순) */
    Optional<Long> findOldestUnfinishedId();

    /**
     * 끝나지 않은 작업이면 잠가서 돌려줍니다. 트랜잭션 안에서 불러야 합니다. (끝날 때까지 잠김)
     * 다른 서버가 이미 잠갔으면 기다리지 않고 빈 값을 돌려줍니다. (FOR UPDATE SKIP LOCKED)
     * → 서버가 여러 대여도 한 작업을 한 대만 진행합니다.
     */
    Optional<StorageScan> lockIfUnfinished(long scanId);

    /** 이 시각보다 먼저 시작한 작업 중 가장 최근 것의 번호 (오래된 알림 정리 기준) */
    Optional<Long> findNewestIdStartedBefore(Instant time);

    /** 최근 작업 limit 개 (최근 것부터) */
    List<StorageScan> findRecent(int limit);
}
