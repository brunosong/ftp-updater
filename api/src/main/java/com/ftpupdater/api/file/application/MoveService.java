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
import com.ftpupdater.api.file.application.port.out.PendingMovePort;
import com.ftpupdater.api.file.domain.PendingMove;
import com.ftpupdater.api.file.StorageTargetExistsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/**
 * [유스케이스 구현] 파일이나 폴더를 다른 폴더로 옮기기.
 *
 * 순서:
 *   1) 옮길 수 있는지 확인 (권한이 있는지, 있는지, 옮길 곳에 같은 이름이 없는지)
 *   2) "누가 이것을 어디로 옮기려 한다"를 먼저 적어 둠 (pending_move)
 *   3) 저장소에서 옮김
 *   4) 한 트랜잭션으로: 목록의 위치 바꾸기 + 파일마다 기록 + 2) 에서 적은 줄 지우기 (MoveFinisher)
 *
 * 2) 를 먼저 하는 이유: 3) 과 4) 사이에 서버가 꺼지거나 DB 가 끊겨도 누가 옮겼는지 남아 있어야 합니다.
 * 3) 이 실패해도 2) 의 줄은 그대로 둡니다. 저장소가 "실패"라고 답해도 사실은 옮겨졌을 수 있어서입니다.
 * 남은 줄은 PendingMoveFinishService 가 파일이 어느 자리에 있는지 보고 마무리합니다. (docs/옮기기 방식.md)
 */
@Service
class MoveService implements MoveUseCase {

    private static final Logger log = LoggerFactory.getLogger(MoveService.class);

    private final FileStoragePort fileStorage;
    private final LoadStoredFilePort loadStoredFilePort;
    private final PendingMovePort pendingMovePort;
    private final MoveFinisher moveFinisher;
    private final FolderAccess folderAccess;

    MoveService(FileStoragePort fileStorage, LoadStoredFilePort loadStoredFilePort,
                PendingMovePort pendingMovePort, MoveFinisher moveFinisher, FolderAccess folderAccess) {
        this.fileStorage = fileStorage;
        this.loadStoredFilePort = loadStoredFilePort;
        this.pendingMovePort = pendingMovePort;
        this.moveFinisher = moveFinisher;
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

        // 2) 옮기겠다고 먼저 적기 → 3) 저장소에서 옮기기
        PendingMove pending = newPendingMove(requester, false, folderPath, fileName, targetFolderPath, file.fileSize());
        writeDownAndMove(pending);

        // 4) 목록, 기록
        moveFinisher.finishFile(pending);

        log.info("옮기기 {}: {} → {}/{} 를 {} 로", pending.moveId(), requester.username(), folderPath, fileName, targetFolderPath);
        return new MoveResult(pending.moveId(), newPath, 1);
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

        // 2) 옮기겠다고 먼저 적기 → 3) 저장소에서 옮기기 (폴더 하나만 옮기면 안의 것들은 따라감)
        PendingMove pending = newPendingMove(requester, true, FolderPaths.parentOf(folderPath),
                FolderPaths.nameOf(folderPath), targetFolderPath, 0);
        writeDownAndMove(pending);

        // 4) 목록(안의 폴더·파일 경로까지 모두), 기록(파일마다 한 줄)
        int fileCount = moveFinisher.finishFolder(pending).orElse(0); // 0: 너무 오래 걸려서 마무리 작업이 먼저 끝냄

        log.info("폴더 옮기기 {}: {} → {} 를 {} 로 (파일 {}개)",
                pending.moveId(), requester.username(), folderPath, newFolderPath, fileCount);
        return new MoveResult(pending.moveId(), newFolderPath, fileCount);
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

    private static PendingMove newPendingMove(Requester requester, boolean isFolder, String folderPath, String name,
                                              String targetFolderPath, long fileSize) {
        return new PendingMove(UUID.randomUUID().toString(), requester.username(), requester.displayName(), isFolder,
                folderPath, name, targetFolderPath, fileSize,
                requester.clientIp(), requester.clientVersion(), Instant.now());
    }

    private void writeDownAndMove(PendingMove pending) {
        pendingMovePort.save(pending);
        try {
            fileStorage.move(pending.folderPath(), pending.name(), pending.targetFolderPath());
        } catch (StorageTargetExistsException e) {
            // 하나도 옮기지 않은 것이 확실하므로 적은 줄을 지웁니다. 남겨 두면 원래 있던 것을 우리가 옮긴 것으로 착각합니다.
            pendingMovePort.remove(pending.moveId());
            throw e;
        }
    }
}
