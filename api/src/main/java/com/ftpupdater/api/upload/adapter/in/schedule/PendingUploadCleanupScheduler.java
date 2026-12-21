package com.ftpupdater.api.upload.adapter.in.schedule;

import com.ftpupdater.api.upload.application.port.in.CleanUpPendingUploadsUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * [입력 어댑터] 정해진 시각에 "완료하지 않은 직접 올리기 정리"를 부릅니다.
 * HTTP 요청 대신 시계가 유스케이스를 부르는 입구입니다.
 *
 * 매시 정각(UTC). 기한이 하루라서 한 시간마다 돌면 충분합니다.
 */
@Component
class PendingUploadCleanupScheduler {

    private final CleanUpPendingUploadsUseCase cleanUpPendingUploadsUseCase;

    PendingUploadCleanupScheduler(CleanUpPendingUploadsUseCase cleanUpPendingUploadsUseCase) {
        this.cleanUpPendingUploadsUseCase = cleanUpPendingUploadsUseCase;
    }

    @Scheduled(cron = "0 0 * * * *", zone = "UTC")
    void cleanUpEveryHour() {
        cleanUpPendingUploadsUseCase.cleanUpExpired();
    }
}
