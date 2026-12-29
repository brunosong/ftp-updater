package com.ftpupdater.admin.event.application;

import com.ftpupdater.admin.event.application.port.in.BrowseEventUseCase;
import com.ftpupdater.admin.event.application.port.in.EventTargetNotFoundException;
import com.ftpupdater.admin.event.application.port.out.EventTargetChangePort;
import com.ftpupdater.admin.event.application.port.out.EventTargetPort;
import com.ftpupdater.admin.event.application.port.out.UnsentEventPort;
import com.ftpupdater.admin.event.domain.EventCounts;
import com.ftpupdater.admin.event.domain.EventTarget;
import com.ftpupdater.admin.event.domain.EventTargetChange;
import com.ftpupdater.admin.event.domain.EventTargetSummary;
import com.ftpupdater.admin.event.domain.SentEvent;
import com.ftpupdater.admin.event.domain.UnsentEvent;
import com.ftpupdater.admin.event.domain.UnsentKind;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/** [유스케이스 구현] 보낼 곳, 못 보낸 이벤트, 보낸 이벤트, 변경 기록 보기 */
@Service
class BrowseEventService implements BrowseEventUseCase {

    private final EventTargetPort targetPort;
    private final UnsentEventPort eventPort;
    private final EventTargetChangePort changePort;

    BrowseEventService(EventTargetPort targetPort, UnsentEventPort eventPort, EventTargetChangePort changePort) {
        this.targetPort = targetPort;
        this.eventPort = eventPort;
        this.changePort = changePort;
    }

    @Override
    public List<EventTargetSummary> listTargets(String afterName, int size) {
        return targetPort.findSummaries(afterName, size);
    }

    @Override
    public EventTarget getTarget(long targetId) {
        return targetPort.find(targetId).orElseThrow(() -> new EventTargetNotFoundException("보낼 곳을 찾을 수 없습니다. (번호 " + targetId + ")"));
    }

    @Override
    public EventCounts countUnsent(long targetId) {
        return eventPort.count(targetId);
    }

    @Override
    public List<UnsentEvent> listUnsent(long targetId, UnsentKind kind, Instant afterTime, Long afterId, int size) {
        return eventPort.findUnsent(targetId, kind, afterTime, afterId, size);
    }

    @Override
    public List<SentEvent> listSent(long targetId, Instant beforeTime, Long beforeId, int size) {
        return eventPort.findSent(targetId, beforeTime, beforeId, size);
    }

    @Override
    public List<EventTargetChange> listChanges(Long targetId, Long beforeId, int size) {
        return changePort.find(targetId, beforeId, size);
    }
}
