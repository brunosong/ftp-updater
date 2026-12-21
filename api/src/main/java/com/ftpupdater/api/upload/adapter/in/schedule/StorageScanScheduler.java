package com.ftpupdater.api.upload.adapter.in.schedule;

import com.ftpupdater.api.upload.application.port.in.RunStorageScanUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * [입력 어댑터] 정해진 시각에 저장소 점검을 부릅니다.
 *
 *   30초마다 : 끝나지 않은 작업을 한 조각만큼 진행 (없으면 아무 일도 안 함)
 *   주 1회   : 대사(맞춰 보기)를 새로 시작. app.storage-scan.reconcile-cron (UTC).
 *              기본 토요일 17:00 UTC = 한국 일요일 새벽 2시
 *
 * 저장소가 SFTP 면 둘 다 아무 일도 하지 않습니다.
 */
@Component
class StorageScanScheduler {

    private final RunStorageScanUseCase runStorageScanUseCase;

    StorageScanScheduler(RunStorageScanUseCase runStorageScanUseCase) {
        this.runStorageScanUseCase = runStorageScanUseCase;
    }

    /** 앞 조각이 끝난 뒤 30초 쉬고 다음 조각. (조각이 길어져도 겹치지 않음) */
    @Scheduled(fixedDelay = 30, initialDelay = 30, timeUnit = TimeUnit.SECONDS)
    void runNextSlice() {
        runStorageScanUseCase.runNextSlice();
    }

    @Scheduled(cron = "${app.storage-scan.reconcile-cron}", zone = "UTC")
    void startScheduledReconcile() {
        runStorageScanUseCase.startScheduledReconcile();
    }
}
