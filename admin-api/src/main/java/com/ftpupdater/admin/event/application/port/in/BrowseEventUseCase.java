package com.ftpupdater.admin.event.application.port.in;

import com.ftpupdater.admin.event.domain.EventCounts;
import com.ftpupdater.admin.event.domain.EventTarget;
import com.ftpupdater.admin.event.domain.EventTargetChange;
import com.ftpupdater.admin.event.domain.EventTargetSummary;
import com.ftpupdater.admin.event.domain.SentEvent;
import com.ftpupdater.admin.event.domain.UnsentEvent;
import com.ftpupdater.admin.event.domain.UnsentKind;

import java.time.Instant;
import java.util.List;

/**
 * [입력 포트] 보낼 곳과 이벤트 보기. 목록은 모두 나눠서 가져옵니다. (지난 쪽의 마지막 줄 값을 주면 그다음부터. 첫 쪽이면 null)
 */
public interface BrowseEventUseCase {

    List<EventTargetSummary> listTargets(String afterName, int size);

    EventTarget getTarget(long targetId);

    EventCounts countUnsent(long targetId);

    /** 못 보낸 것. WAITING 은 보낼 시각이 빠른 것부터, STOPPED 는 오래된 것부터 (이때 afterTime 은 쓰지 않음) */
    List<UnsentEvent> listUnsent(long targetId, UnsentKind kind, Instant afterTime, Long afterId, int size);

    /** 보낸 것. 최근 것부터 */
    List<SentEvent> listSent(long targetId, Instant beforeTime, Long beforeId, int size);

    /** 변경 기록. 최근 것부터. targetId 가 null 이면 모든 곳 */
    List<EventTargetChange> listChanges(Long targetId, Long beforeId, int size);
}
