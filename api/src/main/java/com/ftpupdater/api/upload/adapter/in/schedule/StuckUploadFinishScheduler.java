package com.ftpupdater.api.upload.adapter.in.schedule;

import com.ftpupdater.api.upload.application.port.in.FinishStuckUploadsUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * [입력 어댑터] 1분마다 "마무리하다 멈춘 직접 올리기 끝내기"를 부릅니다.
 * 멈춘 것이 없으면 인덱스로 한 번 묻고 끝나서 부담이 거의 없습니다.
 */
@Component
class StuckUploadFinishScheduler {

    private final FinishStuckUploadsUseCase finishStuckUploadsUseCase;

    StuckUploadFinishScheduler(FinishStuckUploadsUseCase finishStuckUploadsUseCase) {
        this.finishStuckUploadsUseCase = finishStuckUploadsUseCase;
    }

    @Scheduled(cron = "45 * * * * *", zone = "UTC")
    void finishEveryMinute() {
        finishStuckUploadsUseCase.finishStuck();
    }
}
