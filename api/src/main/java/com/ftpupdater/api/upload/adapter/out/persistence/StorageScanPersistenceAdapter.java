package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.upload.application.port.out.StorageMismatchPort;
import com.ftpupdater.api.upload.application.port.out.StorageScanPort;
import com.ftpupdater.api.upload.domain.StorageMismatch;
import com.ftpupdater.api.upload.domain.StorageScan;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * [출력 어댑터] 저장소 점검 포트(StorageScanPort, StorageMismatchPort)를 JPA로 구현합니다.
 */
@Component
class StorageScanPersistenceAdapter implements StorageScanPort, StorageMismatchPort {

    private final StorageScanJpaRepository scanRepository;
    private final StorageMismatchJpaRepository mismatchRepository;

    StorageScanPersistenceAdapter(StorageScanJpaRepository scanRepository,
                                  StorageMismatchJpaRepository mismatchRepository) {
        this.scanRepository = scanRepository;
        this.mismatchRepository = mismatchRepository;
    }

    // ═════════════════════════ 작업 ═════════════════════════

    /**
     * 같은 범위(전체 / 같은 폴더)에 끝나지 않은 작업이 이미 있으면 DB 의 UNIQUE 인덱스(uk_storage_scan_one_unfinished)가 거절합니다.
     * "먼저 있나 보고 넣기"는 두 요청이 동시에 오면 둘 다 통과할 수 있어서, DB 가 막게 했습니다.
     */
    @Override
    public Optional<StorageScan> saveNewIfNoneUnfinished(StorageScan scan) {
        try {
            StorageScanJpaEntity saved = scanRepository.saveAndFlush(new StorageScanJpaEntity(scan));
            return Optional.of(saved.toDomain());
        } catch (DataIntegrityViolationException e) {
            return Optional.empty();
        }
    }

    @Override
    @Transactional
    public void update(StorageScan scan) {
        StorageScanJpaEntity entity = scanRepository.findById(scan.id()).orElseThrow();
        entity.copyProgressFrom(scan);
    }

    @Override
    public Optional<StorageScan> find(long scanId) {
        return scanRepository.findById(scanId).map(StorageScanJpaEntity::toDomain);
    }

    @Override
    public Optional<Long> findOldestUnfinishedId() {
        List<Long> ids = scanRepository.findUnfinishedIds(Limit.of(1));
        if (ids.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(ids.get(0));
    }

    @Override
    public Optional<StorageScan> lockIfUnfinished(long scanId) {
        return scanRepository.lockIfUnfinished(scanId).map(StorageScanJpaEntity::toDomain);
    }

    @Override
    public Optional<Long> findNewestIdStartedBefore(Instant time) {
        return scanRepository.findNewestIdStartedBefore(time);
    }

    @Override
    public List<StorageScan> findRecent(int limit) {
        List<StorageScan> scans = new ArrayList<>();
        for (StorageScanJpaEntity entity : scanRepository.findAllByOrderByIdDesc(Limit.of(limit))) {
            scans.add(entity.toDomain());
        }
        return scans;
    }

    // ═════════════════════════ 어긋난 곳 ═════════════════════════

    @Override
    @Transactional
    public void saveAll(List<StorageMismatch> mismatches) {
        List<StorageMismatchJpaEntity> entities = new ArrayList<>();
        for (StorageMismatch mismatch : mismatches) {
            entities.add(new StorageMismatchJpaEntity(mismatch));
        }
        mismatchRepository.saveAll(entities);
    }

    @Override
    public List<StorageMismatch> findByScan(long scanId, Long afterId, int size) {
        List<StorageMismatchJpaEntity> entities;
        if (afterId == null) {
            entities = mismatchRepository.findByScanIdOrderById(scanId, Limit.of(size));
        } else {
            entities = mismatchRepository.findByScanIdAndIdGreaterThanOrderById(scanId, afterId, Limit.of(size));
        }

        List<StorageMismatch> mismatches = new ArrayList<>();
        for (StorageMismatchJpaEntity entity : entities) {
            mismatches.add(entity.toDomain());
        }
        return mismatches;
    }

    @Override
    @Transactional
    public int deleteForScansUpTo(long scanId, int limit) {
        return mismatchRepository.deleteForScansUpTo(scanId, limit);
    }
}
