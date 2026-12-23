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
 */
@Service
class MoveService implements MoveUseCase {

    private static final Logger log = LoggerFactory.getLogger(MoveService.class);

    private final FileStoragePort fileStorage;
    private final LoadStoredFilePort loadStoredFilePort;
    private final SaveStoredFilePort saveStoredFilePort;
    private final FileRecorder fileRecorder;
    private final FolderAccess folderAccess;

    MoveService(FileStoragePort fileStorage, LoadStoredFilePort loadStoredFilePort,
                SaveStoredFilePort saveStoredFilePort, FileRecorder fileRecorder,
                FolderAccess folderAccess) {
        this.fileStorage = fileStorage;
        this.loadStoredFilePort = loadStoredFilePort;
        this.saveStoredFilePort = saveStoredFilePort;
        this.fileRecorder = fileRecorder;
        this.folderAccess = folderAccess;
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

        // 3) 목록에서 옮기기
        saveStoredFilePort.moveFile(folderPath, fileName, targetFolderPath);

        // 4) 기록
        String moveId = newMoveId();
        saveMoveRecord(requester, file, targetFolderPath, moveId, Instant.now());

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

        // 3) 목록에서 옮기기 (안의 폴더·파일 경로까지 모두)
        saveStoredFilePort.moveFolder(folderPath, newFolderPath);

        // 4) 기록: 파일마다 한 줄
        String moveId = newMoveId();
        Instant now = Instant.now();
        for (StoredFile file : files) {
            String newFileFolder = FolderPaths.replaceStart(file.folderPath(), folderPath, newFolderPath);
            saveMoveRecord(requester, file, newFileFolder, moveId, now);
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
