package com.ftpupdater.api.event.adapter.in.schedule;

import com.ftpupdater.api.event.application.port.in.SendEventsUseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * [입력 어댑터] 5초마다 이벤트 보내기를 부릅니다. (이벤트 워커의 시계)
 * 설정 app.event.worker-enabled 가 false 면 이 서버는 보내지 않고 쌓기만 합니다.
 */
@Component
@ConditionalOnProperty(name = "app.event.worker-enabled", havingValue = "true")
class EventSendScheduler {

    private final SendEventsUseCase sendEventsUseCase;

    EventSendScheduler(SendEventsUseCase sendEventsUseCase) {
        this.sendEventsUseCase = sendEventsUseCase;
    }

    @Scheduled(fixedDelay = 5, initialDelay = 5, timeUnit = TimeUnit.SECONDS)
    void sendEveryFiveSeconds() {
        sendEventsUseCase.startSending();
    }
}
