package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.CleanUpPendingUploadsUseCase;
import com.ftpupdater.api.upload.application.port.out.DirectUploadPort;
import com.ftpupdater.api.upload.application.port.out.PendingUploadPort;
import com.ftpupdater.api.upload.domain.PendingUpload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * [유스케이스 구현] 기한이 지나도록 완료하지 않은 직접 올리기를 정리합니다.
 *
 * 주소만 받고 안 올렸거나, 올리고 완료를 알리지 않은 경우입니다.
 * 받는 자리의 파일과 요청만 지웁니다. 진짜 자리의 파일은 처음부터 바뀐 적이 없어서 기록할 일도 없습니다.
 * (서버 로그에는 남김)
 *
 * 한 번에 다 읽지 않고 100개씩 나눠서 처리합니다. (쌓인 것이 많아도 메모리에 다 올리지 않게)
 * 서버가 여러 대여서 같은 시각에 여러 번 돌아도 괜찮습니다. 지우기는 여러 번 해도 결과가 같습니다.
 */
@Service
class PendingUploadCleanupService implements CleanUpPendingUploadsUseCase {

    private static final Logger log = LoggerFactory.getLogger(PendingUploadCleanupService.class);

    private static final int BATCH_SIZE = 100;

    private final Optional<DirectUploadPort> directUploadPort;
    private final PendingUploadPort pendingUploadPort;

    PendingUploadCleanupService(Optional<DirectUploadPort> directUploadPort, PendingUploadPort pendingUploadPort) {
        this.directUploadPort = directUploadPort;
        this.pendingUploadPort = pendingUploadPort;
    }

    @Override
    public int cleanUpExpired() {
        if (directUploadPort.isEmpty()) {
            return 0; // SFTP 저장소: 직접 올리기가 없어서 정리할 것도 없음
        }

        Instant now = Instant.now();
        int cleanedCount = 0;
        while (true) {
            List<PendingUpload> expired = pendingUploadPort.findExpired(now, BATCH_SIZE);
            for (PendingUpload pending : expired) {
                cleanUp(pending);
                cleanedCount++;
            }
            if (expired.size() < BATCH_SIZE) {
                break;
            }
        }

        if (cleanedCount > 0) {
            log.info("완료하지 않은 직접 올리기 {}개를 정리했습니다.", cleanedCount);
        }
        return cleanedCount;
    }

    /** 받는 자리의 파일을 먼저 지우고, 그다음 요청을 지웁니다. (거꾸로 하면 파일 지우기에 실패했을 때 파일이 남음) */
    private void cleanUp(PendingUpload pending) {
        directUploadPort.get().deleteReceived(pending.uploadId());
        pendingUploadPort.delete(pending.uploadId());
        log.info("완료하지 않은 직접 올리기 정리 {}: {} → {}/{} (시작 {})", pending.uploadId(), pending.username(),
                pending.folderPath(), pending.fileName(), pending.requestedAt());
    }
}
