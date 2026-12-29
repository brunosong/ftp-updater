package com.ftpupdater.api.file.application;

import com.ftpupdater.api.file.application.port.in.FinishPendingMovesUseCase;
import com.ftpupdater.api.file.application.port.out.FileStoragePort;
import com.ftpupdater.api.file.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.file.application.port.out.PendingMovePort;
import com.ftpupdater.api.file.StoredFile;
import com.ftpupdater.api.file.domain.PendingMove;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * [유스케이스 구현] 중간에 끊긴 옮기기를 마무리합니다.
 *
 * 저장소에서 파일이 어느 자리에 있는지 보고, 목록과 기록이 따라갑니다.
 *   - 옛 자리에 있음: 옮기지 않은 것 → 줄만 지움 (사용자는 실패를 봤으므로 필요하면 다시 옮김)
 *   - 새 자리에만 있음: 옮긴 것 → 목록을 바꾸고 빠진 기록을 채움
 *   - 폴더가 일부만 옮겨짐(S3): 남은 파일을 마저 옮긴 뒤 목록과 기록
 */
@Service
class PendingMoveFinishService implements FinishPendingMovesUseCase {

    private static final Logger log = LoggerFactory.getLogger(PendingMoveFinishService.class);

    /** 이보다 오래된 것만 봅니다. 지금 옮기고 있는 요청을 건드리지 않으려고 넉넉히 둡니다. */
    static final Duration WAIT_BEFORE_FINISH = Duration.ofMinutes(15);

    /** 한 번에 볼 개수. 남은 것은 다음 차례(1분 뒤)에 봅니다. */
    private static final int BATCH_SIZE = 100;

    private final FileStoragePort fileStorage;
    private final LoadStoredFilePort loadStoredFilePort;
    private final PendingMovePort pendingMovePort;
    private final MoveFinisher moveFinisher;

    PendingMoveFinishService(FileStoragePort fileStorage, LoadStoredFilePort loadStoredFilePort,
                             PendingMovePort pendingMovePort, MoveFinisher moveFinisher) {
        this.fileStorage = fileStorage;
        this.loadStoredFilePort = loadStoredFilePort;
        this.pendingMovePort = pendingMovePort;
        this.moveFinisher = moveFinisher;
    }

    @Override
    public int finishPending() {
        Instant before = Instant.now().minus(WAIT_BEFORE_FINISH);
        int finishedCount = 0;
        for (PendingMove pending : pendingMovePort.findRequestedBefore(before, BATCH_SIZE)) {
            try {
                if (finishOne(pending)) {
                    finishedCount++;
                }
            } catch (RuntimeException e) {
                // 하나가 안 된다고 뒤의 것까지 막히지 않게, 줄을 남겨 두고 다음 것으로 갑니다.
                log.warn("끊긴 옮기기를 마무리하지 못했습니다. 다음에 다시 합니다 {}: {} → {} - {}",
                        pending.moveId(), pending.oldPath(), pending.newPath(), e.getMessage());
            }
        }
        return finishedCount;
    }

    /** @return 빠진 기록을 채웠으면 true */
    private boolean finishOne(PendingMove pending) {
        boolean finished;
        if (pending.isFolder()) {
            finished = finishFolder(pending);
        } else {
            finished = finishFile(pending);
        }
        if (finished) {
            log.warn("끊긴 옮기기를 마무리했습니다 {}: {} 가 {} 를 {} 로 (요청 {})", pending.moveId(), pending.username(),
                    pending.oldPath(), pending.newPath(), pending.requestedAt());
        }
        return finished;
    }

    private boolean finishFile(PendingMove pending) {
        boolean inOldPlace = fileStorage.exists(pending.folderPath(), pending.name());
        if (inOldPlace && !isUploadedAgain(pending)) {
            return drop(pending, "파일이 원래 자리에 있음");
        }
        if (!fileStorage.exists(pending.targetFolderPath(), pending.name())) {
            return drop(pending, "옮길 자리에 파일이 없음");
        }
        return moveFinisher.finishFile(pending);
    }

    private boolean finishFolder(PendingMove pending) {
        if (!loadStoredFilePort.folderExists(pending.oldPath())) {
            return drop(pending, "원래 폴더가 목록에 없음 (다시 옮겨서 이미 기록됨)");
        }
        if (loadStoredFilePort.folderExists(pending.newPath())) {
            // 그사이 누가 옮길 자리에 같은 이름의 폴더를 만듦. 섞으면 안 되므로 사람이 봐야 합니다.
            throw new IllegalStateException("옮길 자리에 같은 이름의 폴더가 새로 생겼습니다. 확인이 필요합니다.");
        }
        if (!fileStorage.continueFolderMove(pending.folderPath(), pending.name(), pending.targetFolderPath())) {
            return drop(pending, "폴더를 하나도 옮기지 않음");
        }
        return moveFinisher.finishFolder(pending).isPresent();
    }

    /** 옮긴 것이 아니어서 줄만 지웁니다. 목록과 기록은 그대로입니다. */
    private boolean drop(PendingMove pending, String reason) {
        pendingMovePort.remove(pending.moveId());
        log.info("옮기지 않은 요청 정리 {}: {} → {} ({})", pending.moveId(), pending.oldPath(), pending.newPath(), reason);
        return false;
    }

    /** 옮기기를 요청한 뒤에 옛 자리에 같은 이름의 새 파일이 올라왔나 */
    private boolean isUploadedAgain(PendingMove pending) {
        Optional<StoredFile> file = loadStoredFilePort.findFile(pending.folderPath(), pending.name());
        return file.isPresent() && file.get().modifiedAt().isAfter(pending.requestedAt());
    }
}
