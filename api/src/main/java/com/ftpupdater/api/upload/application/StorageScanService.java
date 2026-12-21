package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.StorageScanAlreadyRunningException;
import com.ftpupdater.api.upload.application.port.in.StorageScanNotFoundException;
import com.ftpupdater.api.upload.application.port.in.StorageScanNotSupportedException;
import com.ftpupdater.api.upload.application.port.in.StorageScanUseCase;
import com.ftpupdater.api.upload.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.StorageListingPort;
import com.ftpupdater.api.upload.application.port.out.StorageMismatchPort;
import com.ftpupdater.api.upload.application.port.out.StorageScanPort;
import com.ftpupdater.api.upload.domain.ScanKind;
import com.ftpupdater.api.upload.domain.StorageMismatch;
import com.ftpupdater.api.upload.domain.StorageScan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * [유스케이스 구현] 저장소 점검 시작하기와 결과 보기 (관리자 페이지).
 * 실제로 훑는 일은 StorageScanRunner 가 뒤에서 조금씩 합니다.
 */
@Service
class StorageScanService implements StorageScanUseCase {

    private static final Logger log = LoggerFactory.getLogger(StorageScanService.class);

    private static final int RECENT_SCAN_COUNT = 20;

    private final Optional<StorageListingPort> storageListingPort;
    private final StorageScanPort scanPort;
    private final StorageMismatchPort mismatchPort;
    private final LoadStoredFilePort loadStoredFilePort;

    StorageScanService(Optional<StorageListingPort> storageListingPort, StorageScanPort scanPort,
                       StorageMismatchPort mismatchPort, LoadStoredFilePort loadStoredFilePort) {
        this.storageListingPort = storageListingPort;
        this.scanPort = scanPort;
        this.mismatchPort = mismatchPort;
        this.loadStoredFilePort = loadStoredFilePort;
    }

    @Override
    public StorageScan start(ScanKind kind, String startedBy) {
        checkSupported();
        // 끝나지 않은 작업이 있으면 시작하지 않음. (DB 가 하나만 받아 줌. 두 번 눌러도, 서버가 여러 대여도)
        StorageScan saved = scanPort.saveNewIfNoneUnfinished(StorageScan.start(kind, startedBy, Instant.now()))
                .orElseThrow(StorageScanAlreadyRunningException::new);
        log.info("저장소 점검 #{} 시작 ({}): {}", saved.id(), kind, startedBy);
        return saved;
    }

    /**
     * 할 수 있는지 확인합니다.
     *   - 저장소를 훑는 기능이 있어야 함 (지금은 S3 만)
     *   - DB 의 이름 정렬이 저장소와 같아야 함 (2단계에서 둘을 이름순으로 나란히 맞춰 봄)
     */
    private void checkSupported() {
        if (storageListingPort.isEmpty()) {
            throw new StorageScanNotSupportedException("저장소 점검은 S3 저장소에서만 할 수 있습니다. (app.storage.type: s3)");
        }
        if (!loadStoredFilePort.sortsNamesByByteOrder()) {
            throw new StorageScanNotSupportedException(
                    "DB 의 정렬 규칙이 C 가 아니라서 저장소와 이름순을 맞출 수 없습니다. (DB 를 LC_COLLATE 'C' 로 만들어야 함)");
        }
    }

    @Override
    public List<StorageScan> findRecent() {
        return scanPort.findRecent(RECENT_SCAN_COUNT);
    }

    @Override
    public StorageScan find(long scanId) {
        return scanPort.find(scanId).orElseThrow(() -> new StorageScanNotFoundException(scanId));
    }

    @Override
    public List<StorageMismatch> findMismatches(long scanId, Long afterId, int size) {
        find(scanId); // 없는 작업이면 404
        return mismatchPort.findByScan(scanId, afterId, Math.min(size, 500));
    }
}
