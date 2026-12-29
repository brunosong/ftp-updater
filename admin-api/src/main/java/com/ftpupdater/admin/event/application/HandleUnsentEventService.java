package com.ftpupdater.admin.event.application;

import com.ftpupdater.admin.common.request.Operator;
import com.ftpupdater.admin.event.application.port.in.EventTargetNotFoundException;
import com.ftpupdater.admin.event.application.port.in.HandleUnsentEventUseCase;
import com.ftpupdater.admin.event.application.port.out.EventTargetPort;
import com.ftpupdater.admin.event.application.port.out.UnsentEventPort;
import com.ftpupdater.admin.event.domain.EventTarget;
import com.ftpupdater.admin.event.domain.EventTargetChangeAction;
import com.ftpupdater.admin.event.domain.UnsentKind;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * [유스케이스 구현] 못 보낸 이벤트를 다시 보내게 하거나 버립니다. 바꾸는 일과 변경 기록이 한 트랜잭션입니다.
 * 여기서 직접 보내지 않습니다. "지금 보내도 됨"으로 바꿔 두면 api 서버의 워커가 몇 초 안에 가져갑니다.
 */
@Service
class HandleUnsentEventService implements HandleUnsentEventUseCase {

    /** 변경 기록에 이름까지 적을 파일 수 */
    private static final int NAMES_IN_RECORD = 10;

    private final EventTargetPort targetPort;
    private final UnsentEventPort eventPort;
    private final EventTargetChangeRecorder recorder;

    HandleUnsentEventService(EventTargetPort targetPort, UnsentEventPort eventPort, EventTargetChangeRecorder recorder) {
        this.targetPort = targetPort;
        this.eventPort = eventPort;
        this.recorder = recorder;
    }

    @Override
    @Transactional
    public Handled resend(Operator operator, long targetId, List<Long> eventIds) {
        EventTarget target = find(targetId);
        return finish(operator, EventTargetChangeAction.RESEND, target, eventPort.resend(targetId, eventIds, Instant.now()));
    }

    @Override
    @Transactional
    public Handled resendAllStopped(Operator operator, long targetId) {
        EventTarget target = find(targetId);
        return finish(operator, EventTargetChangeAction.RESEND, target,
                eventPort.resendStopped(targetId, MAX_AT_ONCE, Instant.now()));
    }

    @Override
    @Transactional
    public Handled discard(Operator operator, long targetId, List<Long> eventIds) {
        EventTarget target = find(targetId);
        return finish(operator, EventTargetChangeAction.DISCARD, target, eventPort.delete(targetId, eventIds));
    }

    @Override
    @Transactional
    public Handled discardAll(Operator operator, long targetId, UnsentKind kind) {
        EventTarget target = find(targetId);
        return finish(operator, EventTargetChangeAction.DISCARD, target, eventPort.deleteAll(targetId, kind, MAX_AT_ONCE));
    }

    private EventTarget find(long targetId) {
        return targetPort.find(targetId)
                .orElseThrow(() -> new EventTargetNotFoundException("보낼 곳을 찾을 수 없습니다. (번호 " + targetId + ")"));
    }

    private Handled finish(Operator operator, EventTargetChangeAction action, EventTarget target, List<String> paths) {
        if (!paths.isEmpty()) {
            recorder.record(operator, action, target, describe(paths));
        }
        return new Handled(paths.size(), paths.size() == MAX_AT_ONCE);
    }

    /** "이벤트 12건: /영상/a.mp4, /영상/b.mp4 … 외 2건" */
    private static String describe(List<String> paths) {
        String text = "이벤트 " + paths.size() + "건: "
                + String.join(", ", paths.subList(0, Math.min(paths.size(), NAMES_IN_RECORD)));
        if (paths.size() > NAMES_IN_RECORD) {
            text += " … 외 " + (paths.size() - NAMES_IN_RECORD) + "건";
        }
        return text;
    }
}
