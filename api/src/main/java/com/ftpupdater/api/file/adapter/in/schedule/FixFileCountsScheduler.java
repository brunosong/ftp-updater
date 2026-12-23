package com.ftpupdater.api.file.adapter.in.schedule;

import com.ftpupdater.api.file.application.port.in.FixFileCountsUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * [입력 어댑터] 일주일에 한 번 "폴더의 파일 수 바로잡기"를 부릅니다.
 * 토요일 15:00 UTC = 한국 일요일 0시. 사람이 적고, 주 1회 대사(17:00 UTC)보다 먼저 끝나게 두 시간 앞에 둡니다.
 */
@Component
class FixFileCountsScheduler {

    private final FixFileCountsUseCase fixFileCountsUseCase;

    FixFileCountsScheduler(FixFileCountsUseCase fixFileCountsUseCase) {
        this.fixFileCountsUseCase = fixFileCountsUseCase;
    }

    @Scheduled(cron = "0 0 15 * * SAT", zone = "UTC")
    void fixEveryWeek() {
        fixFileCountsUseCase.fixWrongCounts();
    }
}
