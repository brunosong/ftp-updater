package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.file.FileStorageException;
import com.ftpupdater.api.file.StorageFileState;
import com.ftpupdater.api.upload.application.port.in.SettleFtpUploadsUseCase;
import com.ftpupdater.api.upload.application.port.out.FtpDirectUploadPort;
import com.ftpupdater.api.upload.application.port.out.PendingFtpUploadPort;
import com.ftpupdater.api.upload.domain.PendingFtpUpload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * [유스케이스 구현] 완료를 알리지 못한 FTP 올리기를 찾아서 기록합니다.
 *
 * 요청마다 저장소를 다시 보고 셋 중 하나로 정합니다:
 *   - 다 들어왔음               → 시작한 사람 이름으로 기록
 *   - 아직 안 들어왔고 기한 전   → 그대로 둠 (올리는 중일 수 있음)
 *   - 기한이 지났음             → 요청을 지움. 바뀌긴 했는데 크기가 다르면 잘린 파일일 수 있어서 경고를 남김
 *
 * 100개씩 나눠서 봅니다. 서버가 여러 대여서 동시에 돌아도 요청을 먼저 지운 쪽만 기록합니다.
 */
@Service
class FtpUploadSettleService implements SettleFtpUploadsUseCase {

    private static final Logger log = LoggerFactory.getLogger(FtpUploadSettleService.class);

    private static final int BATCH_SIZE = 100;

    /** 방금 들어온 파일은 앱이 곧 완료를 알릴 것이므로 건드리지 않습니다. (서버가 먼저 기록하면 앱에는 실패로 보임) */
    private static final Duration LEAVE_TO_CLIENT = Duration.ofMinutes(15);

    private final Optional<FtpDirectUploadPort> ftpDirectUploadPort;
    private final PendingFtpUploadPort pendingFtpUploadPort;
    private final FtpUploadRecorder ftpUploadRecorder;

    FtpUploadSettleService(Optional<FtpDirectUploadPort> ftpDirectUploadPort, PendingFtpUploadPort pendingFtpUploadPort,
                           FtpUploadRecorder ftpUploadRecorder) {
        this.ftpDirectUploadPort = ftpDirectUploadPort;
        this.pendingFtpUploadPort = pendingFtpUploadPort;
        this.ftpUploadRecorder = ftpUploadRecorder;
    }

    @Override
    public int settle(Instant now) {
        if (ftpDirectUploadPort.isEmpty()) {
            return 0;
        }
        int recordedCount = 0;
        String lastUploadId = "";
        while (true) {
            List<PendingFtpUpload> uploads = pendingFtpUploadPort.findNext(lastUploadId, BATCH_SIZE);
            for (PendingFtpUpload pending : uploads) {
                if (settleOne(ftpDirectUploadPort.get(), pending, now)) {
                    recordedCount++;
                }
                lastUploadId = pending.uploadId();
            }
            if (uploads.size() < BATCH_SIZE) {
                return recordedCount;
            }
        }
    }

    /** @return 기록을 남겼으면 true */
    private boolean settleOne(FtpDirectUploadPort ftp, PendingFtpUpload pending, Instant now) {
        Optional<StorageFileState> stateNow;
        try {
            stateNow = ftp.findState(pending.folderPath(), pending.fileName());
        } catch (FileStorageException e) {
            log.warn("FTP 직접 올리기 {} 를 저장소에서 확인하지 못했습니다. 다음에 다시 봅니다: {}", pending.uploadId(), e.getMessage());
            return false;
        }

        if (pending.hasArrived(stateNow)) {
            boolean justArrived = stateNow.get().lastModified().isAfter(now.minus(LEAVE_TO_CLIENT));
            if (justArrived) {
                return false;
            }
            log.info("완료를 알리지 못한 FTP 직접 올리기를 저장소에서 찾아 기록합니다: {}", pending.uploadId());
            return ftpUploadRecorder.record(pending, stateNow.get()).isPresent();
        }

        if (pending.isExpiredAt(now)) {
            dropExpired(pending, stateNow);
        }
        return false;
    }

    private void dropExpired(PendingFtpUpload pending, Optional<StorageFileState> stateNow) {
        if (pending.isChanged(stateNow)) {
            log.warn("FTP 직접 올리기가 끝나지 않았는데 파일이 바뀌었습니다. 잘린 파일일 수 있으니 확인하세요: {} → {}/{} (약속한 크기 {}바이트, 지금 {})",
                    pending.username(), pending.folderPath(), pending.fileName(), pending.fileSize(), stateNow);
        } else {
            log.info("올리지 않은 FTP 직접 올리기 정리 {}: {} → {}/{}", pending.uploadId(), pending.username(),
                    pending.folderPath(), pending.fileName());
        }
        pendingFtpUploadPort.delete(pending.uploadId());
    }
}
