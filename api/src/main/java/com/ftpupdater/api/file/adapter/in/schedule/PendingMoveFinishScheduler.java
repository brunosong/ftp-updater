package com.ftpupdater.api.file.adapter.in.schedule;

import com.ftpupdater.api.file.application.port.in.FinishPendingMovesUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * [입력 어댑터] 1분마다 "중간에 끊긴 옮기기 마무리"를 부릅니다.
 * 남은 것이 없으면 인덱스로 한 번 묻고 끝나서 부담이 거의 없습니다.
 */
@Component
class PendingMoveFinishScheduler {

    private final FinishPendingMovesUseCase finishPendingMovesUseCase;

    PendingMoveFinishScheduler(FinishPendingMovesUseCase finishPendingMovesUseCase) {
        this.finishPendingMovesUseCase = finishPendingMovesUseCase;
    }

    @Scheduled(cron = "15 * * * * *", zone = "UTC")
    void finishEveryMinute() {
        finishPendingMovesUseCase.finishPending();
    }
}
