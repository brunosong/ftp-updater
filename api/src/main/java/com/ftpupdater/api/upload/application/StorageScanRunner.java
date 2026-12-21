package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.RunStorageScanUseCase;
import com.ftpupdater.api.upload.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.SaveStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.StorageListingPage;
import com.ftpupdater.api.upload.application.port.out.StorageListingPort;
import com.ftpupdater.api.upload.application.port.out.StorageMismatchPort;
import com.ftpupdater.api.upload.application.port.out.StorageScanPort;
import com.ftpupdater.api.upload.domain.FolderPaths;
import com.ftpupdater.api.upload.domain.MismatchKind;
import com.ftpupdater.api.upload.domain.ScanKind;
import com.ftpupdater.api.upload.domain.ScanPhase;
import com.ftpupdater.api.upload.domain.ScanStatus;
import com.ftpupdater.api.upload.domain.StorageEntry;
import com.ftpupdater.api.upload.domain.StorageMismatch;
import com.ftpupdater.api.upload.domain.StorageScan;
import com.ftpupdater.api.upload.domain.StoredFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * [유스케이스 구현] 저장소 점검을 뒤에서 한 조각씩 진행합니다. (스케줄러가 30초마다 부름)
 *
 * 왜 조각으로 나누나: 저장소에 파일이 1억 개면 한 번에 다 볼 수 없습니다. (메모리, 시간, DB 잠금)
 *   조각 하나 = 저장소·DB 에 1,000개씩 20번 묻기. 끝나면 "어디까지 봤나"를 저장하고 다음 조각으로.
 *   서버가 꺼졌다 켜져도 저장해 둔 자리부터 이어서 합니다.
 *
 * 범위: 저장소 전체(하위 폴더까지), 또는 폴더 하나(그 폴더 바로 안의 파일과 하위 폴더 이름만).
 *
 * 두 단계로 봅니다.
 *   1단계 저장소 → 목록: 저장소 파일을 이름순으로 1,000개씩 받아, 목록에 있는지 폴더별로 한 번에 물어봄
 *     - 목록에 없음: 가져오기면 목록에 넣고, 대사면 "기록 없이 생김"으로 알림
 *     - 크기가 다름: 둘 다 "기록 없이 바뀜"으로 알림 (목록은 고치지 않음)
 *   2단계 목록 → 저장소 (대사만): 목록의 폴더를 경로순으로 돌며, 폴더 안 파일을 1,000개씩 저장소와 맞춰 봄
 *     - 저장소에 없음: "기록 없이 사라짐"으로 알림
 *
 * 조각 하나는 트랜잭션 하나입니다. 작업 줄을 잠그고(FOR UPDATE SKIP LOCKED) 하므로 서버가 여러 대여도
 * 한 작업을 동시에 두 대가 진행하지 않습니다. 조각이 실패하면 그 조각에서 한 일은 모두 되돌아갑니다.
 */
@Service
class StorageScanRunner implements RunStorageScanUseCase {

    private static final Logger log = LoggerFactory.getLogger(StorageScanRunner.class);

    /** 정해진 때 자동으로 시작한 작업의 "누가" */
    static final String AUTOMATIC = "자동";

    /** 오래된 알림을 지울 때 한 번에 지우는 개수 (한 번에 다 지우면 DB 를 오래 잡음) */
    private static final int DELETE_BATCH_SIZE = 10_000;

    private static final int MAX_ERROR_LENGTH = 1000;

    private final Optional<StorageListingPort> storageListingPort;
    private final StorageScanPort scanPort;
    private final StorageMismatchPort mismatchPort;
    private final LoadStoredFilePort loadStoredFilePort;
    private final SaveStoredFilePort saveStoredFilePort;
    private final StorageScanProperties properties;
    private final TransactionTemplate transaction;

    StorageScanRunner(Optional<StorageListingPort> storageListingPort, StorageScanPort scanPort,
                      StorageMismatchPort mismatchPort, LoadStoredFilePort loadStoredFilePort,
                      SaveStoredFilePort saveStoredFilePort, StorageScanProperties properties,
                      TransactionTemplate transaction) {
        this.storageListingPort = storageListingPort;
        this.scanPort = scanPort;
        this.mismatchPort = mismatchPort;
        this.loadStoredFilePort = loadStoredFilePort;
        this.saveStoredFilePort = saveStoredFilePort;
        this.properties = properties;
        this.transaction = transaction;
    }

    // ═════════════════════════ 정해진 때 (주 1회) ═════════════════════════

    @Override
    public void startScheduledReconcile() {
        if (storageListingPort.isEmpty() || !loadStoredFilePort.sortsNamesByByteOrder()) {
            log.debug("저장소 점검을 할 수 없는 환경이라 자동 대사를 건너뜁니다.");
            return;
        }
        deleteOldMismatches();

        Optional<StorageScan> saved = scanPort.saveNewIfNoneUnfinished(
                StorageScan.start(ScanKind.RECONCILE, null, AUTOMATIC, Instant.now()));
        if (saved.isEmpty()) {
            log.info("저장소 전체를 보는 점검이 진행 중이라 이번 자동 대사는 건너뜁니다.");
            return;
        }
        log.info("저장소 점검 #{} 시작 (RECONCILE): {}", saved.get().id(), AUTOMATIC);
    }

    /** 오래된 작업의 알림(어긋난 곳)을 나눠서 지웁니다. 작업 줄은 남깁니다. (누가·언제·몇 개 찾았나는 남음) */
    private void deleteOldMismatches() {
        Instant keepFrom = Instant.now().minus(Duration.ofDays(properties.mismatchKeepDays()));
        Optional<Long> oldScanId = scanPort.findNewestIdStartedBefore(keepFrom);
        if (oldScanId.isEmpty()) {
            return;
        }
        int deletedCount = 0;
        while (true) {
            int deleted = mismatchPort.deleteForScansUpTo(oldScanId.get(), DELETE_BATCH_SIZE);
            deletedCount += deleted;
            if (deleted < DELETE_BATCH_SIZE) {
                break;
            }
        }
        if (deletedCount > 0) {
            log.info("오래된 저장소 점검 알림 {}개를 지웠습니다. (작업 #{} 까지)", deletedCount, oldScanId.get());
        }
    }

    // ═════════════════════════ 한 조각 진행 ═════════════════════════

    @Override
    public void runNextSlice() {
        if (storageListingPort.isEmpty()) {
            return;
        }
        Optional<Long> scanId = scanPort.findOldestUnfinishedId();
        if (scanId.isEmpty()) {
            return;
        }
        runSliceOf(scanId.get());
    }

    /** 이 작업을 한 조각만큼 진행합니다. 실패하면 실패 횟수만 남기고 오류를 밖으로 던지지 않습니다. */
    void runSliceOf(long scanId) {
        try {
            transaction.executeWithoutResult(status -> runSlice(scanId));
        } catch (RuntimeException e) {
            // 조각에서 한 일은 되돌아갔음. 실패 횟수만 따로 저장 (여러 번 연달아 실패하면 멈춤)
            log.warn("저장소 점검 #{} 조각 실패: {}", scanId, e.getMessage());
            transaction.executeWithoutResult(status -> recordFailure(scanId, e));
        }
    }

    private void runSlice(long scanId) {
        Optional<StorageScan> locked = scanPort.lockIfUnfinished(scanId);
        if (locked.isEmpty()) {
            return; // 다른 서버가 이 작업을 진행하는 중이거나, 막 끝났음
        }
        StorageScan scan = locked.get();
        scan.markRunning();

        if (scan.phase() == ScanPhase.STORAGE_TO_LIST) {
            scanStorageToList(scan);
        } else {
            scanListToStorage(scan);
        }

        scan.sliceSucceeded();
        scanPort.update(scan);
        logProgress(scan);
    }

    private void recordFailure(long scanId, RuntimeException error) {
        Optional<StorageScan> locked = scanPort.lockIfUnfinished(scanId);
        if (locked.isEmpty()) {
            return;
        }
        StorageScan scan = locked.get();
        scan.sliceFailed(shorten(error.getMessage()), Instant.now());
        scanPort.update(scan);
        if (scan.status() == ScanStatus.FAILED) {
            log.warn("저장소 점검 #{} 이 {}번 연달아 실패해서 멈췄습니다: {}",
                    scanId, StorageScan.MAX_FAILURES, scan.lastError());
        }
    }

    private void logProgress(StorageScan scan) {
        if (scan.isFinished()) {
            log.info("저장소 점검 #{} 끝 ({}): 본 파일 {}개, 목록에 넣음 {}개, 어긋난 곳 {}개",
                    scan.id(), scan.kind(), scan.scannedCount(), scan.importedCount(), scan.mismatchCount());
            return;
        }
        log.debug("저장소 점검 #{} 진행: {} 본 파일 {}개", scan.id(), scan.phase(), scan.scannedCount());
    }

    // ═════════════════════════ 1단계: 저장소 → 목록 ═════════════════════════

    private void scanStorageToList(StorageScan scan) {
        StorageListingPort listing = storageListingPort.orElseThrow();

        for (int pageNumber = 0; pageNumber < properties.pagesPerSlice(); pageNumber++) {
            StorageListingPage page = listing.listFiles(scan.folderPath(), scan.storagePosition(), properties.pageSize());
            compareWithList(scan, page.entries());
            addChildFolders(scan, page.childFolderPaths());
            scan.storageScannedUpTo(page.lastPosition(), page.entries().size());

            if (!page.hasMore()) {
                scan.finishStorageToList(Instant.now());
                return;
            }
        }
    }

    /** 저장소에서 본 파일들을 목록과 맞춰 봅니다. 목록에는 폴더마다 한 번씩 묻습니다. (파일마다 묻지 않음) */
    private void compareWithList(StorageScan scan, List<StorageEntry> entries) {
        Instant changedAfter = Instant.now().minus(properties.recentChangeGrace());
        List<StorageMismatch> found = new ArrayList<>();
        List<StoredFile> filesToImport = new ArrayList<>();

        Map<String, List<StorageEntry>> entriesByFolder = groupByFolder(scan, entries, found);
        for (Map.Entry<String, List<StorageEntry>> folder : entriesByFolder.entrySet()) {
            Map<String, StoredFile> listedFiles = loadStoredFilePort.findFilesNamed(folder.getKey(), namesOf(folder.getValue()));
            for (StorageEntry entry : folder.getValue()) {
                compareOne(scan, entry, listedFiles.get(entry.fileName()), changedAfter, found, filesToImport);
            }
        }

        if (!filesToImport.isEmpty()) {
            scan.addImported(saveStoredFilePort.addFilesIfAbsent(filesToImport));
        }
        saveMismatches(scan, found);
    }

    /**
     * 폴더 하나를 볼 때 저장소에서 본 하위 폴더: 가져오기면 목록에 없는 것만 넣어서 화면에 보이게 합니다.
     * (그 안의 파일은 넣지 않음. 그 폴더에 들어가서 다시 불러오면 됨) 대사는 파일만 맞춰 봅니다.
     */
    private void addChildFolders(StorageScan scan, List<String> childFolderPaths) {
        if (scan.kind() != ScanKind.IMPORT || childFolderPaths.isEmpty()) {
            return;
        }
        List<String> supported = new ArrayList<>();
        List<StorageMismatch> found = new ArrayList<>();
        for (String childFolderPath : childFolderPaths) {
            if (FolderPaths.isSupported(childFolderPath)) {
                supported.add(childFolderPath);
            } else {
                found.add(mismatch(scan, MismatchKind.UNSUPPORTED_NAME, null, childFolderPath + "/", null, null));
            }
        }
        saveStoredFilePort.addFoldersIfAbsent(supported);
        saveMismatches(scan, found);
    }

    /** 폴더별로 묶습니다. 이름을 목록에 넣을 수 없는 것은 바로 알림으로. */
    private Map<String, List<StorageEntry>> groupByFolder(StorageScan scan, List<StorageEntry> entries,
                                                          List<StorageMismatch> found) {
        Map<String, List<StorageEntry>> entriesByFolder = new LinkedHashMap<>();
        for (StorageEntry entry : entries) {
            if (!entry.hasSupportedName()) {
                found.add(mismatch(scan, MismatchKind.UNSUPPORTED_NAME, null, entry.rawName(), entry.fileSize(), null));
                continue;
            }
            entriesByFolder.computeIfAbsent(entry.folderPath(), folderPath -> new ArrayList<>()).add(entry);
        }
        return entriesByFolder;
    }

    /**
     * 저장소의 파일 하나와 목록의 같은 이름(없으면 null)을 맞춰 봅니다.
     *
     * 대사는 방금 바뀐 파일을 건너뜁니다: 이 프로그램이 저장소에는 넣었는데 목록은 아직 안 고친 순간일 수 있어서.
     * 가져오기는 건너뛰지 않습니다: 사이버덕으로 막 넣은 파일을 바로 보이게 하려고 누르는 것이고,
     *   그 순간 이 프로그램으로 올리는 중이던 파일이라도 곧 올리기가 끝나며 "올린 사람"을 제대로 덮어 적습니다.
     */
    private void compareOne(StorageScan scan, StorageEntry entry, StoredFile listed, Instant changedAfter,
                            List<StorageMismatch> found, List<StoredFile> filesToImport) {
        if (scan.kind() == ScanKind.RECONCILE && entry.lastModified().isAfter(changedAfter)) {
            return;
        }
        if (listed == null && scan.kind() == ScanKind.IMPORT) {
            // 올린 사람은 모름(null): 이 프로그램을 거치지 않고 원래 있던 파일. 화면에는 "기록 없음"으로 보임
            filesToImport.add(new StoredFile(entry.folderPath(), entry.fileName(), entry.fileSize(),
                    entry.lastModified(), null));
            return;
        }
        if (listed == null) {
            found.add(mismatch(scan, MismatchKind.NOT_IN_LIST, entry.folderPath(), entry.fileName(),
                    entry.fileSize(), null));
            return;
        }
        if (listed.fileSize() != entry.fileSize()) {
            found.add(mismatch(scan, MismatchKind.SIZE_DIFFERENT, entry.folderPath(), entry.fileName(),
                    entry.fileSize(), listed.fileSize()));
        }
    }

    // ═════════════════════════ 2단계: 목록 → 저장소 (대사만) ═════════════════════════

    /**
     * 목록의 폴더를 경로순으로 돌며 폴더 안 파일을 저장소와 맞춰 봅니다. (폴더 하나 작업이면 그 폴더만)
     * 조각 하나에서: 파일은 pageSize × pagesPerSlice 개까지, 폴더는 pageSize 개까지 넘어갑니다.
     * (빈 폴더가 아주 많아도 조각 하나가 너무 길어지지 않게 폴더 수도 셉니다)
     */
    private void scanListToStorage(StorageScan scan) {
        int maxFiles = properties.pageSize() * properties.pagesPerSlice();
        int filesChecked = 0;
        int foldersMoved = 0;

        String folderPath = firstFolderOf(scan);
        String afterName = scan.listAfterName();

        while (filesChecked < maxFiles && foldersMoved < properties.pageSize()) {
            List<StoredFile> files = loadStoredFilePort.findFiles(folderPath, afterName, properties.pageSize());
            if (!files.isEmpty()) {
                checkExistInStorage(scan, folderPath, afterName, files);
                afterName = files.get(files.size() - 1).fileName();
                filesChecked += files.size();
            }
            scan.listScannedUpTo(folderPath, afterName, files.size());

            if (files.size() == properties.pageSize()) {
                continue; // 이 폴더에 파일이 더 있음
            }

            Optional<String> nextFolder = nextFolderOf(scan, folderPath);
            if (nextFolder.isEmpty()) {
                scan.finishListToStorage(Instant.now());
                return;
            }
            folderPath = nextFolder.get();
            afterName = null;
            foldersMoved++;
            scan.listScannedUpTo(folderPath, null, 0);
        }
    }

    /** 2단계를 어느 폴더부터: 이어서 하는 중이면 그 폴더, 아니면 폴더 작업은 그 폴더, 전체는 맨 위 */
    private static String firstFolderOf(StorageScan scan) {
        if (scan.listFolderPath() != null) {
            return scan.listFolderPath();
        }
        if (scan.isWholeStorage()) {
            return FolderPaths.ROOT;
        }
        return scan.folderPath();
    }

    /** 다음 폴더: 폴더 하나 작업이면 없음(끝), 전체면 경로순으로 다음 폴더 */
    private Optional<String> nextFolderOf(StorageScan scan, String folderPath) {
        if (!scan.isWholeStorage()) {
            return Optional.empty();
        }
        return loadStoredFilePort.findNextFolderPath(folderPath);
    }

    /** 목록의 파일들(한 폴더, 이름순)이 저장소에 있는지 봅니다. 없는 것은 "기록 없이 사라짐" */
    private void checkExistInStorage(StorageScan scan, String folderPath, String afterName, List<StoredFile> files) {
        List<String> names = new ArrayList<>();
        for (StoredFile file : files) {
            names.add(file.fileName());
        }
        Set<String> existing = storageListingPort.orElseThrow().keepExisting(folderPath, afterName, names);

        List<String> missingNames = new ArrayList<>();
        for (String name : names) {
            if (!existing.contains(name)) {
                missingNames.add(name);
            }
        }
        if (missingNames.isEmpty()) {
            return;
        }

        // 목록에 한 번 더 묻기: 그 사이에 이 프로그램으로 지웠거나(목록에서도 빠짐) 방금 올린 파일은 빼려고
        Instant changedAfter = Instant.now().minus(properties.recentChangeGrace());
        Map<String, StoredFile> stillListed = loadStoredFilePort.findFilesNamed(folderPath, missingNames);
        List<StorageMismatch> found = new ArrayList<>();
        for (String name : missingNames) {
            StoredFile listed = stillListed.get(name);
            if (listed == null || listed.modifiedAt().isAfter(changedAfter)) {
                continue;
            }
            found.add(mismatch(scan, MismatchKind.NOT_IN_STORAGE, folderPath, name, null, listed.fileSize()));
        }
        saveMismatches(scan, found);
    }

    // ═════════════════════════ 도우미 ═════════════════════════

    /**
     * 찾은 것을 저장합니다. 작업 하나에 maxMismatchesPerScan 개까지만 저장하고, 넘는 것은 수만 셉니다.
     * (가져오기 전에 대사를 돌리면 저장소의 모든 파일이 "목록에 없음"이라 1억 줄이 쌓일 수 있어서)
     */
    private void saveMismatches(StorageScan scan, List<StorageMismatch> found) {
        if (found.isEmpty()) {
            return;
        }
        long room = properties.maxMismatchesPerScan() - scan.mismatchCount();
        if (room > 0) {
            int saveCount = (int) Math.min(room, found.size());
            mismatchPort.saveAll(found.subList(0, saveCount));
        }
        scan.addMismatches(found.size());
    }

    private static StorageMismatch mismatch(StorageScan scan, MismatchKind kind, String folderPath, String fileName,
                                            Long storageSize, Long listSize) {
        return new StorageMismatch(null, scan.id(), kind, folderPath, fileName, storageSize, listSize, Instant.now());
    }

    private static List<String> namesOf(List<StorageEntry> entries) {
        List<String> names = new ArrayList<>();
        for (StorageEntry entry : entries) {
            names.add(entry.fileName());
        }
        return names;
    }

    private static String shorten(String message) {
        if (message == null) {
            return "알 수 없는 오류";
        }
        if (message.length() <= MAX_ERROR_LENGTH) {
            return message;
        }
        return message.substring(0, MAX_ERROR_LENGTH);
    }
}
