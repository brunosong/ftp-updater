package com.ftpupdater.api.scan.application;

import com.ftpupdater.api.permission.FolderAction;
import com.ftpupdater.api.permission.FolderAccess;
import com.ftpupdater.api.file.FileCatalogForScan;
import com.ftpupdater.api.file.StorageListingPort;
import com.ftpupdater.api.scan.application.port.in.StorageScanAlreadyRunningException;
import com.ftpupdater.api.scan.application.port.in.StorageScanNotFoundException;
import com.ftpupdater.api.scan.application.port.in.StorageScanNotSupportedException;
import com.ftpupdater.api.scan.application.port.in.StorageScanUseCase;
import com.ftpupdater.api.scan.application.port.out.StorageMismatchPort;
import com.ftpupdater.api.scan.application.port.out.StorageScanPort;
import com.ftpupdater.api.scan.domain.ScanKind;
import com.ftpupdater.api.scan.domain.StorageMismatch;
import com.ftpupdater.api.scan.domain.StorageScan;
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
    private final FileCatalogForScan fileCatalog;
    private final StorageScanRunner runner;
    private final FolderAccess folderAccess;

    StorageScanService(Optional<StorageListingPort> storageListingPort, StorageScanPort scanPort,
                       StorageMismatchPort mismatchPort, FileCatalogForScan fileCatalog,
                       StorageScanRunner runner, FolderAccess folderAccess) {
        this.storageListingPort = storageListingPort;
        this.scanPort = scanPort;
        this.mismatchPort = mismatchPort;
        this.fileCatalog = fileCatalog;
        this.runner = runner;
        this.folderAccess = folderAccess;
    }

    @Override
    public StorageScan start(ScanKind kind, String folderPath, String startedBy) {
        checkSupported();
        // 같은 범위에 끝나지 않은 작업이 있으면 시작하지 않음. (DB 가 하나만 받아 줌. 두 번 눌러도, 서버가 여러 대여도)
        StorageScan saved = scanPort.saveNewIfNoneUnfinished(StorageScan.start(kind, folderPath, startedBy, Instant.now()))
                .orElseThrow(() -> new StorageScanAlreadyRunningException(folderPath));
        log.info("저장소 점검 #{} 시작 ({}, {}): {}", saved.id(), kind, scopeText(folderPath), startedBy);

        if (saved.isWholeStorage()) {
            return saved;
        }
        // 폴더 하나: 첫 조각을 바로 함. 다 못 끝내면 나머지는 스케줄러가 이어서 함
        runner.runSliceOf(saved.id());
        return find(saved.id());
    }

    @Override
    public StorageScan importFolder(String folderPath, String startedBy) {
        folderAccess.check(startedBy, folderPath, FolderAction.VIEW);
        return start(ScanKind.IMPORT, folderPath, startedBy);
    }

    private static String scopeText(String folderPath) {
        if (folderPath == null) {
            return "저장소 전체";
        }
        return "폴더 " + folderPath;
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
        if (!fileCatalog.sortsNamesByByteOrder()) {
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
