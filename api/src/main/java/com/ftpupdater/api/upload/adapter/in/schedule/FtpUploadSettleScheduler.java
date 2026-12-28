package com.ftpupdater.api.upload.adapter.in.schedule;

import com.ftpupdater.api.upload.application.port.in.SettleFtpUploadsUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * [입력 어댑터] 10분마다 "완료를 알리지 못한 FTP 올리기 기록하기"를 부릅니다.
 */
@Component
class FtpUploadSettleScheduler {

    private final SettleFtpUploadsUseCase settleFtpUploadsUseCase;

    FtpUploadSettleScheduler(SettleFtpUploadsUseCase settleFtpUploadsUseCase) {
        this.settleFtpUploadsUseCase = settleFtpUploadsUseCase;
    }

    @Scheduled(cron = "0 */10 * * * *", zone = "UTC")
    void settleEveryTenMinutes() {
        settleFtpUploadsUseCase.settle(Instant.now());
    }
}
