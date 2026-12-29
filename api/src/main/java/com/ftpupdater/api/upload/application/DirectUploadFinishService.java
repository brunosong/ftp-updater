package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.file.DirectUploadPort;
import com.ftpupdater.api.file.FileCatalog;
import com.ftpupdater.api.file.StoredFile;
import com.ftpupdater.api.record.FileAction;
import com.ftpupdater.api.upload.application.port.in.FinishStuckUploadsUseCase;
import com.ftpupdater.api.upload.application.port.out.PendingUploadPort;
import com.ftpupdater.api.upload.domain.FinishingUpload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * [유스케이스 구현] 마무리하다 멈춘 직접 올리기를 이어서 끝냅니다.
 *
 * 어디까지 했는지는 저장소의 "받는 자리"를 보면 압니다.
 *   - 받는 자리에 파일이 있음: 아직 다 옮기지 못함 → 다시 옮기고 기록 (같은 파일이라 두 번 옮겨도 괜찮음)
 *   - 받는 자리에 파일이 없음: 이미 진짜 자리로 옮김 → 빠진 기록만 채움
 *
 * 멈춰 있는 사이에 다른 사람이 같은 파일을 새로 올리거나 지웠으면, 옛 파일로 덮어쓰지 않습니다.
 */
@Service
class DirectUploadFinishService implements FinishStuckUploadsUseCase {

    private static final Logger log = LoggerFactory.getLogger(DirectUploadFinishService.class);

    /** 이보다 오래된 것만 봅니다. 큰 파일은 진짜 자리로 옮기는 데 몇 분 걸릴 수 있어서 넉넉히 둡니다. */
    static final Duration WAIT_BEFORE_FINISH = Duration.ofMinutes(15);

    /** 한 번에 볼 개수. 남은 것은 다음 차례(1분 뒤)에 봅니다. */
    private static final int BATCH_SIZE = 100;

    private final Optional<DirectUploadPort> directUploadPort;
    private final PendingUploadPort pendingUploadPort;
    private final FileCatalog fileCatalog;
    private final DirectUploadRecorder directUploadRecorder;

    DirectUploadFinishService(Optional<DirectUploadPort> directUploadPort, PendingUploadPort pendingUploadPort,
                              FileCatalog fileCatalog, DirectUploadRecorder directUploadRecorder) {
        this.directUploadPort = directUploadPort;
        this.pendingUploadPort = pendingUploadPort;
        this.fileCatalog = fileCatalog;
        this.directUploadRecorder = directUploadRecorder;
    }

    @Override
    public int finishStuck() {
        if (directUploadPort.isEmpty()) {
            return 0; // SFTP 저장소: 직접 올리기가 없음
        }
        Instant before = Instant.now().minus(WAIT_BEFORE_FINISH);
        int recordedCount = 0;
        for (FinishingUpload upload : pendingUploadPort.findFinishingBefore(before, BATCH_SIZE)) {
            try {
                if (finishOne(directUploadPort.get(), upload)) {
                    recordedCount++;
                }
            } catch (RuntimeException e) {
                // 하나가 안 된다고 뒤의 것까지 막히지 않게, 줄을 남겨 두고 다음 것으로 갑니다.
                log.warn("멈춘 직접 올리기를 끝내지 못했습니다. 다음에 다시 합니다 {}: {}", upload.uploadId(), e.getMessage());
            }
        }
        return recordedCount;
    }

    /** @return 기록을 남겼으면 true */
    private boolean finishOne(DirectUploadPort storage, FinishingUpload upload) {
        boolean stillInReceivingPlace = storage.findReceivedSize(upload.uploadId()).isPresent();
        boolean changedAfter = isChangedAfter(upload);

        if (stillInReceivingPlace && changedAfter) {
            storage.deleteReceived(upload.uploadId());
            pendingUploadPort.delete(upload.uploadId());
            log.warn("멈춘 직접 올리기를 버립니다. 그 뒤에 같은 파일이 바뀌었습니다 {}: {} → {}/{} (마무리 시작 {})",
                    upload.uploadId(), upload.username(), upload.folderPath(), upload.fileName(), upload.finishingAt());
            return false;
        }
        if (stillInReceivingPlace) {
            storage.moveIntoPlace(upload.uploadId(), upload.folderPath(), upload.fileName());
        }
        log.warn("멈춘 직접 올리기를 이어서 끝냅니다: {} (마무리 시작 {})", upload.uploadId(), upload.finishingAt());
        return directUploadRecorder.record(upload, !changedAfter).isPresent();
    }

    /** 마무리를 시작한 뒤에 다른 사람이 같은 파일을 새로 올렸거나, 지우거나 옮겼나 (목록을 보고 판단) */
    private boolean isChangedAfter(FinishingUpload upload) {
        Optional<StoredFile> file = fileCatalog.findFile(upload.folderPath(), upload.fileName());
        if (file.isEmpty()) {
            return upload.action() == FileAction.OVERWRITE; // 덮어쓰려던 파일이 사라짐
        }
        return file.get().modifiedAt().isAfter(upload.finishingAt());
    }
}
