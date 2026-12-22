package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.FinishPendingDeletesUseCase;
import com.ftpupdater.api.upload.application.port.out.FileStorageException;
import com.ftpupdater.api.upload.application.port.out.FileStoragePort;
import com.ftpupdater.api.upload.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.PendingDeletePort;
import com.ftpupdater.api.upload.domain.FileRecord;
import com.ftpupdater.api.upload.domain.PendingDelete;
import com.ftpupdater.api.upload.domain.StoredFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * [유스케이스 구현] 중간에 끊긴 지우기를 마무리합니다.
 *
 * "지우는 중" 줄이 5분 넘게 남아 있으면 저장소에 직접 물어봅니다.
 *   - 파일이 없음: 정말 지워진 것 → 목록에서 빼고 빠진 기록을 채움
 *   - 파일이 있음: 지워지지 않은 것 → 줄만 지움. 여기서 다시 지우지 않습니다.
 *     (그사이 누가 같은 이름으로 새 파일을 올렸을 수 있어서, 새 파일을 지우면 안 됨)
 */
@Service
class PendingDeleteFinishService implements FinishPendingDeletesUseCase {

    private static final Logger log = LoggerFactory.getLogger(PendingDeleteFinishService.class);

    /** 이보다 오래된 것만 봅니다. 지금 막 지우고 있는 요청을 건드리지 않으려고 넉넉히 둡니다. */
    static final Duration WAIT_BEFORE_FINISH = Duration.ofMinutes(5);

    /** 한 번에 볼 개수. 남은 것은 다음 차례(1분 뒤)에 봅니다. */
    private static final int BATCH_SIZE = 100;

    private final FileStoragePort fileStorage;
    private final LoadStoredFilePort loadStoredFilePort;
    private final PendingDeletePort pendingDeletePort;
    private final DeleteFinisher deleteFinisher;

    PendingDeleteFinishService(FileStoragePort fileStorage, LoadStoredFilePort loadStoredFilePort,
                               PendingDeletePort pendingDeletePort, DeleteFinisher deleteFinisher) {
        this.fileStorage = fileStorage;
        this.loadStoredFilePort = loadStoredFilePort;
        this.pendingDeletePort = pendingDeletePort;
        this.deleteFinisher = deleteFinisher;
    }

    @Override
    public int finishPending() {
        Instant before = Instant.now().minus(WAIT_BEFORE_FINISH);
        int recordedCount = 0;
        for (PendingDelete pending : pendingDeletePort.findRequestedBefore(before, BATCH_SIZE)) {
            try {
                if (finishOne(pending)) {
                    recordedCount++;
                }
            } catch (FileStorageException e) {
                // 저장소에 물어보지 못하면 줄을 남겨 두고 다음 차례에 다시 합니다.
                log.warn("끊긴 삭제를 마무리하지 못했습니다. 다음에 다시 합니다: {}", e.getMessage());
                return recordedCount;
            }
        }
        return recordedCount;
    }

    /** @return 빠진 기록을 채웠으면 true */
    private boolean finishOne(PendingDelete pending) {
        if (fileStorage.exists(pending.folderPath(), pending.fileName())) {
            pendingDeletePort.remove(pending.deleteId());
            log.info("삭제되지 않은 요청 정리: {} → {}/{} (파일이 저장소에 있음)",
                    pending.username(), pending.folderPath(), pending.fileName());
            return false;
        }
        if (isUploadedAgain(pending)) {
            pendingDeletePort.remove(pending.deleteId());
            log.warn("삭제를 요청한 뒤 같은 이름이 새로 올라와 삭제 기록을 채우지 않습니다: {} → {}/{} (요청 {})",
                    pending.username(), pending.folderPath(), pending.fileName(), pending.requestedAt());
            return false;
        }

        Optional<FileRecord> saved = deleteFinisher.finish(pending);
        if (saved.isEmpty()) {
            return false; // 다른 요청이 이미 지우고 기록함
        }
        log.warn("빠진 삭제 기록을 채웠습니다 #{}: {} → {}/{} (요청 {})", saved.get().id(),
                pending.username(), pending.folderPath(), pending.fileName(), pending.requestedAt());
        return true;
    }

    /** 삭제를 요청한 뒤에 같은 이름의 새 파일이 목록에 들어왔나 (새 파일을 목록에서 빼면 안 됨) */
    private boolean isUploadedAgain(PendingDelete pending) {
        Optional<StoredFile> file = loadStoredFilePort.findFile(pending.folderPath(), pending.fileName());
        return file.isPresent() && file.get().modifiedAt().isAfter(pending.requestedAt());
    }
}
