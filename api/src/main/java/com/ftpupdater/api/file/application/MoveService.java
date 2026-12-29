package com.ftpupdater.api.file.application;

import com.ftpupdater.api.permission.FolderAction;
import com.ftpupdater.api.permission.FolderAccess;
import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.file.FolderPaths;
import com.ftpupdater.api.file.StoredFile;
import com.ftpupdater.api.file.StoredFileNotFoundException;
import com.ftpupdater.api.file.application.port.in.InvalidMoveException;
import com.ftpupdater.api.file.application.port.in.MoveResult;
import com.ftpupdater.api.file.application.port.in.MoveTargetExistsException;
import com.ftpupdater.api.file.application.port.in.MoveUseCase;
import com.ftpupdater.api.file.application.port.in.StoredFolderNotFoundException;
import com.ftpupdater.api.file.application.port.out.FileStoragePort;
import com.ftpupdater.api.file.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.file.application.port.out.SaveStoredFilePort;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.FileRecorder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * [유스케이스 구현] 파일이나 폴더를 다른 폴더로 옮기기.
 *
 * 순서:
 *   1) 옮길 수 있는지 확인 (권한이 있는지, 있는지, 옮길 곳에 같은 이름이 없는지)
 *   2) 저장소(SFTP)에서 옮김
 *   3) 목록(DB)에서 경로를 바꿈
 *   4) 옮긴 파일마다 기록을 한 줄씩 남김 (모두 같은 작업 번호)
 *
 * 저장소에서 옮기지 못하면 2) 에서 FileStorageException 이 나고, 목록과 기록은 바뀌지 않습니다.
 * 3) 과 4) 는 한 트랜잭션입니다. 그래서 "목록에서는 옮겨졌는데 기록은 없는" 상태가 생기지 않습니다.
 * 3) 이나 4) 가 실패하면 저장소에서 옮긴 것도 되돌립니다.
 */
@Service
class MoveService implements MoveUseCase {

    private static final Logger log = LoggerFactory.getLogger(MoveService.class);

    private final FileStoragePort fileStorage;
    private final LoadStoredFilePort loadStoredFilePort;
    private final SaveStoredFilePort saveStoredFilePort;
    private final FileRecorder fileRecorder;
    private final FolderAccess folderAccess;
    private final TransactionTemplate transaction;

    MoveService(FileStoragePort fileStorage, LoadStoredFilePort loadStoredFilePort,
                SaveStoredFilePort saveStoredFilePort, FileRecorder fileRecorder,
                FolderAccess folderAccess, TransactionTemplate transaction) {
        this.fileStorage = fileStorage;
        this.loadStoredFilePort = loadStoredFilePort;
        this.saveStoredFilePort = saveStoredFilePort;
        this.fileRecorder = fileRecorder;
        this.folderAccess = folderAccess;
        this.transaction = transaction;
    }

    // ═════════════════════════ 파일 하나 ═════════════════════════

    @Override
    public MoveResult moveFile(Requester requester, String folderPath, String fileName, String targetFolderPath) {
        // 1) 확인: 원래 폴더에서는 빼는 것이라 "옮기기·삭제", 옮길 폴더에는 넣는 것이라 "올리기" 권한
        folderAccess.check(requester.username(), folderPath, FolderAction.CHANGE);
        folderAccess.check(requester.username(), targetFolderPath, FolderAction.UPLOAD);
        if (folderPath.equals(targetFolderPath)) {
            throw new InvalidMoveException("이미 그 폴더에 있습니다: " + folderPath);
        }
        StoredFile file = loadStoredFilePort.findFile(folderPath, fileName)
                .orElseThrow(() -> new StoredFileNotFoundException(folderPath, fileName));
        String newPath = FolderPaths.child(targetFolderPath, fileName);
        if (loadStoredFilePort.findFile(targetFolderPath, fileName).isPresent()) {
            throw new MoveTargetExistsException(newPath);
        }

        // 2) 저장소에서 옮기기
        fileStorage.move(folderPath, fileName, targetFolderPath);

        // 3) 목록에서 옮기기 + 4) 기록 (한 트랜잭션)
        String moveId = newMoveId();
        try {
            transaction.executeWithoutResult(status -> {
                saveStoredFilePort.moveFile(folderPath, fileName, targetFolderPath);
                saveMoveRecord(requester, file, targetFolderPath, moveId, Instant.now());
            });
        } catch (RuntimeException e) {
            undoFileMove(folderPath, fileName, targetFolderPath);
            throw e;
        }

        log.info("옮기기 {}: {} → {}/{} 를 {} 로", moveId, requester.username(), folderPath, fileName, targetFolderPath);
        return new MoveResult(moveId, newPath, 1);
    }

    // ═════════════════════════ 폴더 통째로 ═════════════════════════

    @Override
    public MoveResult moveFolder(Requester requester, String folderPath, String targetFolderPath) {
        // 1) 확인: 폴더를 위 폴더에서 빼는 것이라, 폴더 자신이 아니라 "위 폴더"의 권한을 봅니다.
        //    (권한이 걸린 폴더 자체를 그 권한만으로 옮기면, 권한은 예전 경로에 남아 어긋나기 때문)
        folderAccess.check(requester.username(), FolderPaths.parentOf(folderPath), FolderAction.CHANGE);
        folderAccess.check(requester.username(), targetFolderPath, FolderAction.UPLOAD);
        checkFolderCanMove(folderPath, targetFolderPath);
        String newFolderPath = FolderPaths.child(targetFolderPath, FolderPaths.nameOf(folderPath));
        if (loadStoredFilePort.folderExists(newFolderPath)) {
            throw new MoveTargetExistsException(newFolderPath);
        }
        List<StoredFile> files = loadStoredFilePort.findAllFilesInside(folderPath); // 옮기기 전 위치

        // 2) 저장소에서 옮기기 (폴더 하나만 옮기면 안의 것들은 따라감)
        fileStorage.move(FolderPaths.parentOf(folderPath), FolderPaths.nameOf(folderPath), targetFolderPath);

        // 3) 목록에서 옮기기 (안의 폴더·파일 경로까지 모두) + 4) 기록: 파일마다 한 줄 (한 트랜잭션)
        String moveId = newMoveId();
        try {
            transaction.executeWithoutResult(status -> {
                saveStoredFilePort.moveFolder(folderPath, newFolderPath);
                saveFolderMoveRecords(requester, files, folderPath, newFolderPath, moveId);
            });
        } catch (RuntimeException e) {
            undoFolderMove(folderPath, targetFolderPath);
            throw e;
        }

        log.info("폴더 옮기기 {}: {} → {} 를 {} 로 (파일 {}개)",
                moveId, requester.username(), folderPath, newFolderPath, files.size());
        return new MoveResult(moveId, newFolderPath, files.size());
    }

    /** 폴더를 옮길 수 있는지 확인합니다. 안 되면 InvalidMoveException, 폴더가 없으면 StoredFolderNotFoundException */
    private void checkFolderCanMove(String folderPath, String targetFolderPath) {
        if (FolderPaths.ROOT.equals(folderPath)) {
            throw new InvalidMoveException("맨 위 폴더는 옮길 수 없습니다.");
        }
        if (FolderPaths.parentOf(folderPath).equals(targetFolderPath)) {
            throw new InvalidMoveException("이미 그 폴더에 있습니다: " + folderPath);
        }
        if (FolderPaths.isSameOrInside(targetFolderPath, folderPath)) {
            throw new InvalidMoveException("폴더를 자기 자신이나 자기 안의 폴더로 옮길 수 없습니다: " + folderPath);
        }
        if (!loadStoredFilePort.folderExists(folderPath)) {
            throw new StoredFolderNotFoundException(folderPath);
        }
    }

    private void saveFolderMoveRecords(Requester requester, List<StoredFile> files, String folderPath,
                                       String newFolderPath, String moveId) {
        Instant now = Instant.now();
        for (StoredFile file : files) {
            String newFileFolder = FolderPaths.replaceStart(file.folderPath(), folderPath, newFolderPath);
            saveMoveRecord(requester, file, newFileFolder, moveId, now);
        }
    }

    // ═════════════════════════ 되돌리기 ═════════════════════════
    //
    // 목록과 기록을 저장하지 못했을 때, 저장소에서 옮긴 것을 원래 자리로 되돌립니다.
    // 먼저 목록에 원래 위치로 남아 있는지 봅니다. DB 는 저장했는데 "됐다"는 답만 못 받았을 수 있고,
    // 그때 되돌리면 멀쩡한 옮기기를 망가뜨리기 때문입니다.
    // 되돌리지 못해도 원래 오류를 알리는 것이 먼저라서, 로그만 남깁니다. 어긋난 파일은 대사가 찾습니다.

    private void undoFileMove(String folderPath, String fileName, String targetFolderPath) {
        try {
            if (loadStoredFilePort.findFile(folderPath, fileName).isPresent()) {
                fileStorage.move(targetFolderPath, fileName, folderPath);
                log.warn("옮긴 기록을 남기지 못해 저장소의 파일을 되돌림: {}/{}", folderPath, fileName);
            }
        } catch (RuntimeException e) {
            log.error("옮긴 파일을 되돌리지 못함. 목록은 {}/{}, 저장소는 {} 에 있을 수 있음", folderPath, fileName, targetFolderPath, e);
        }
    }

    private void undoFolderMove(String folderPath, String targetFolderPath) {
        try {
            if (loadStoredFilePort.folderExists(folderPath)) {
                fileStorage.move(targetFolderPath, FolderPaths.nameOf(folderPath), FolderPaths.parentOf(folderPath));
                log.warn("옮긴 기록을 남기지 못해 저장소의 폴더를 되돌림: {}", folderPath);
            }
        } catch (RuntimeException e) {
            log.error("옮긴 폴더를 되돌리지 못함. 목록은 {}, 저장소는 {} 안에 있을 수 있음", folderPath, targetFolderPath, e);
        }
    }

    // ═════════════════════════ 도우미 ═════════════════════════

    /** 이번 옮기기의 작업 번호. 이번에 옮긴 파일들의 기록이 모두 같은 번호를 가집니다. */
    private static String newMoveId() {
        return UUID.randomUUID().toString();
    }

    private void saveMoveRecord(Requester requester, StoredFile file, String newFolderPath, String moveId, Instant now) {
        FileRecord record = FileRecord.createMove(requester.username(), requester.displayName(),
                file.folderPath(), newFolderPath, file.fileName(), file.fileSize(),
                requester.clientIp(), requester.clientVersion(), now, moveId);
        fileRecorder.save(record);
    }
}
