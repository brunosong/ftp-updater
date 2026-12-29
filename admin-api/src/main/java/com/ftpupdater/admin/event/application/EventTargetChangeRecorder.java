package com.ftpupdater.admin.event.application;

import com.ftpupdater.admin.common.request.Operator;
import com.ftpupdater.admin.event.application.port.out.EventTargetChangePort;
import com.ftpupdater.admin.event.domain.EventTarget;
import com.ftpupdater.admin.event.domain.EventTargetChange;
import com.ftpupdater.admin.event.domain.EventTargetChangeAction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * 보낼 곳 변경 기록을 남깁니다. "누가"는 토큰에서 꺼낸 값(Operator), "언제"는 서버 시각입니다.
 * 바꾸는 일과 같은 트랜잭션에서 부릅니다.
 */
@Component
class EventTargetChangeRecorder {

    private static final Logger log = LoggerFactory.getLogger(EventTargetChangeRecorder.class);

    private final EventTargetChangePort changePort;

    EventTargetChangeRecorder(EventTargetChangePort changePort) {
        this.changePort = changePort;
    }

    void record(Operator operator, EventTargetChangeAction action, EventTarget target, String detail) {
        changePort.save(new EventTargetChange(null, Instant.now(), operator.username(), operator.displayName(),
                operator.clientIp(), action, target.id(), target.settings().name(), detail));
        log.info("이벤트 보낼 곳 변경: {} 이(가) {} (#{} {})", operator.username(), action, target.id(), target.settings().name());
    }
}
