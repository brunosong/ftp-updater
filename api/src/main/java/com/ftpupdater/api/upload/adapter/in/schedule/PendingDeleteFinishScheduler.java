package com.ftpupdater.api.upload.adapter.in.schedule;

import com.ftpupdater.api.upload.application.port.in.FinishPendingDeletesUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * [입력 어댑터] 1분마다 "중간에 끊긴 지우기 마무리"를 부릅니다.
 * 남은 것이 없으면 인덱스로 한 번 묻고 끝나서 부담이 거의 없습니다.
 */
@Component
class PendingDeleteFinishScheduler {

    private final FinishPendingDeletesUseCase finishPendingDeletesUseCase;

    PendingDeleteFinishScheduler(FinishPendingDeletesUseCase finishPendingDeletesUseCase) {
        this.finishPendingDeletesUseCase = finishPendingDeletesUseCase;
    }

    @Scheduled(cron = "30 * * * * *", zone = "UTC")
    void finishEveryMinute() {
        finishPendingDeletesUseCase.finishPending();
    }
}
