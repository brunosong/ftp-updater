package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.BrowseFilesUseCase;
import com.ftpupdater.api.upload.application.port.in.FolderSummary;
import com.ftpupdater.api.upload.application.port.in.SyncAlreadyRunningException;
import com.ftpupdater.api.upload.application.port.in.SyncResult;
import com.ftpupdater.api.upload.application.port.in.SyncStorageUseCase;
import com.ftpupdater.api.upload.application.port.out.FileStoragePort;
import com.ftpupdater.api.upload.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.SaveStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.StorageFileInfo;
import com.ftpupdater.api.upload.domain.FolderPaths;
import com.ftpupdater.api.upload.domain.StoredFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * [유스케이스 구현] 폴더·파일 목록 보기, 저장소와 목록 맞추기(동기화).
 *
 * 파일 목록은 서버 DB(stored_file, stored_folder)에 있습니다.
 *   - 업로드가 끝나면 UploadRecordService 가 목록을 바로 고칩니다.
 *   - 이 프로그램을 거치지 않은 변경(파일질라 등)은 동기화로 찾아냅니다.
 */
@Service
class FileCatalogService implements BrowseFilesUseCase, SyncStorageUseCase {

    private static final Logger log = LoggerFactory.getLogger(FileCatalogService.class);

    /** 파일 목록 한 번에 돌려주는 최대 개수 */
    private static final int MAX_PAGE_SIZE = 500;

    private final LoadStoredFilePort loadPort;
    private final SaveStoredFilePort savePort;
    private final FileStoragePort fileStorage;

    /** 동기화가 진행 중인지 (한 번에 하나만 돌게) */
    private final AtomicBoolean syncRunning = new AtomicBoolean(false);

    FileCatalogService(LoadStoredFilePort loadPort, SaveStoredFilePort savePort, FileStoragePort fileStorage) {
        this.loadPort = loadPort;
        this.savePort = savePort;
        this.fileStorage = fileStorage;
    }

    // ═════════════════════════ 목록 보기 ═════════════════════════

    @Override
    @Transactional(readOnly = true)
    public List<FolderSummary> listChildFolders(String parentPath) {
        List<String> childPaths = loadPort.findChildFolderPaths(parentPath);
        if (childPaths.isEmpty()) {
            return List.of();
        }

        // 폴더마다 따로 묻지 않고, 파일 수와 하위 폴더 여부를 한 번에 가져옵니다.
        Map<String, Long> fileCounts = loadPort.countFilesByFolder(childPaths);
        Set<String> foldersWithChildren = loadPort.findFoldersHavingChildren(childPaths);

        List<FolderSummary> folders = new ArrayList<>();
        for (String path : childPaths) {
            long fileCount = fileCounts.getOrDefault(path, 0L);
            boolean hasChildren = foldersWithChildren.contains(path);
            folders.add(new FolderSummary(path, FolderPaths.nameOf(path), fileCount, hasChildren));
        }
        return folders;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StoredFile> listFiles(String folderPath, String afterName, int size) {
        int limitedSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
        return loadPort.findFiles(folderPath, afterName, limitedSize);
    }

    // ═════════════════════════ 동기화 ═════════════════════════

    /**
     * 저장소 전체를 훑는 동안 DB 트랜잭션을 잡고 있지 않습니다. (NOT_SUPPORTED)
     * 파일 하나하나의 저장·삭제는 그때그때 따로 저장됩니다. 중간에 실패해도 그때까지 맞춘 것은 남습니다.
     */
    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public SyncResult syncWithStorage(String requestedBy) {
        if (!syncRunning.compareAndSet(false, true)) {
            throw new SyncAlreadyRunningException();
        }
        try {
            return runSync(requestedBy);
        } finally {
            syncRunning.set(false);
        }
    }

    private SyncResult runSync(String requestedBy) {
        log.info("저장소 동기화 시작 (요청: {})", requestedBy);
        long startMillis = System.currentTimeMillis();
        SyncProgress progress = new SyncProgress();

        fileStorage.visitAllFolders((folderPath, files) -> syncOneFolder(folderPath, files, progress));
        removeFoldersNotInStorage(progress);

        long elapsedMillis = System.currentTimeMillis() - startMillis;
        SyncResult result = new SyncResult(progress.folderCount, progress.fileCount,
                progress.addedCount, progress.changedCount, progress.removedCount, elapsedMillis);
        log.info("저장소 동기화 끝: 폴더 {}개, 파일 {}개 (추가 {}, 기록 없이 바뀜 {}, 사라짐 {}), {}ms",
                result.folderCount(), result.fileCount(), result.addedCount(),
                result.changedCount(), result.removedCount(), elapsedMillis);
        return result;
    }

    /** 폴더 하나: 저장소에서 읽은 파일들과 DB 목록을 비교해서 맞춥니다. */
    private void syncOneFolder(String folderPath, List<StorageFileInfo> storageFiles, SyncProgress progress) {
        progress.seenFolders.add(folderPath);
        progress.folderCount++;
        if (!FolderPaths.ROOT.equals(folderPath)) {
            savePort.saveFolder(folderPath);
        }

        // DB에 있는 이 폴더의 파일들 (이름 → 파일). 저장소에서 찾을 때마다 여기서 하나씩 지웁니다.
        Map<String, StoredFile> knownFiles = new HashMap<>();
        for (StoredFile file : loadPort.findAllFiles(folderPath)) {
            knownFiles.put(file.fileName(), file);
        }

        for (StorageFileInfo storageFile : storageFiles) {
            progress.fileCount++;
            StoredFile known = knownFiles.remove(storageFile.name());
            syncOneFile(folderPath, storageFile, known, progress);
        }

        // 남은 것 = DB에는 있는데 저장소에는 없는 파일 → 이 프로그램을 거치지 않고 지워진 것
        for (StoredFile removed : knownFiles.values()) {
            savePort.deleteFile(folderPath, removed.fileName());
            progress.removedCount++;
            log.warn("기록 없이 지워진 파일: {}/{}", folderPath, removed.fileName());
        }
    }

    private void syncOneFile(String folderPath, StorageFileInfo storageFile, StoredFile known, SyncProgress progress) {
        StoredFile found = StoredFile.foundInStorage(folderPath, storageFile.name(),
                storageFile.size(), storageFile.modifiedAt());

        if (known == null) {
            savePort.saveFile(found);
            progress.addedCount++;
            log.debug("목록에 추가: {}/{}", folderPath, storageFile.name());
            return;
        }

        if (known.differsFrom(storageFile.size(), storageFile.modifiedAt())) {
            savePort.saveFile(found); // 올린 사람 기록이 지워짐 (누가 바꿨는지 모르므로)
            progress.changedCount++;
            log.warn("기록 없이 바뀐 파일: {}/{} (이 프로그램을 거치지 않고 바뀜)", folderPath, storageFile.name());
        }
    }

    /** 저장소를 다 훑었는데 한 번도 안 나온 폴더 = 저장소에서 지워진 폴더 → 목록에서 뺍니다. */
    private void removeFoldersNotInStorage(SyncProgress progress) {
        for (String folderPath : loadPort.findAllFolderPaths()) {
            if (progress.seenFolders.contains(folderPath)) {
                continue;
            }
            int removedFiles = savePort.deleteFolder(folderPath);
            progress.removedCount += removedFiles;
            log.warn("기록 없이 지워진 폴더: {} (파일 {}개)", folderPath, removedFiles);
        }
    }

    /** 동기화하면서 세는 숫자들 */
    private static class SyncProgress {
        final Set<String> seenFolders = new HashSet<>();
        int folderCount;
        long fileCount;
        int addedCount;
        int changedCount;
        int removedCount;
    }
}
