package com.ftpupdater.api.event.application;

import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.event.application.port.in.EventTargetNotFoundException;
import com.ftpupdater.api.event.application.port.in.TestEventTargetUseCase;
import com.ftpupdater.api.event.application.port.out.LoadEventTargetPort;
import com.ftpupdater.api.event.application.port.out.SaveTestRecordPort;
import com.ftpupdater.api.event.application.port.out.SendEventPort;
import com.ftpupdater.api.event.domain.SendResult;
import com.ftpupdater.api.event.domain.SendTarget;
import com.ftpupdater.api.event.domain.WaitingEvent;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/**
 * [유스케이스 구현] 관리자가 [시험 보내기]를 눌렀을 때.
 *
 * 워커와 똑같은 코드(SendEventPort)로 보냅니다. 그래서 시험이 되면 진짜 이벤트도 됩니다.
 * 이벤트 표에는 넣지 않습니다. 실패해도 다시 보내지 않고, 앞에 밀린 이벤트를 기다리지도 않습니다.
 * 받는 쪽에는 실제로 요청이 가므로, 누가 시험했는지 변경 기록에 남깁니다.
 */
@Service
class EventTestService implements TestEventTargetUseCase {

    private final LoadEventTargetPort loadEventTargetPort;
    private final SendEventPort sendEventPort;
    private final SaveTestRecordPort saveTestRecordPort;

    EventTestService(LoadEventTargetPort loadEventTargetPort, SendEventPort sendEventPort, SaveTestRecordPort saveTestRecordPort) {
        this.loadEventTargetPort = loadEventTargetPort;
        this.sendEventPort = sendEventPort;
        this.saveTestRecordPort = saveTestRecordPort;
    }

    @Override
    public SendResult sendTest(Requester requester, long targetId) throws InterruptedException {
        SendTarget target = loadEventTargetPort.findSendTarget(targetId)
                .orElseThrow(() -> new EventTargetNotFoundException(targetId));

        SendResult result = sendEventPort.send(target, createTestEvent(requester, targetId));

        String detail = result.succeeded() ? "성공: 받는 쪽이 " + result.httpStatus() + " 로 답함" : "실패: " + result.error();
        saveTestRecordPort.saveTest(requester, target, detail, Instant.now());
        return result;
    }

    /** 받는 쪽 담당자가 보고 시험인 줄 알 수 있는 이름으로 */
    private static WaitingEvent createTestEvent(Requester requester, long targetId) {
        Instant now = Instant.now();
        return new WaitingEvent(0, UUID.randomUUID().toString(), targetId, "NEW", "/시험", null, "시험 보내기.txt", 0,
                requester.username(), requester.displayName(), now, 1, now);
    }
}
