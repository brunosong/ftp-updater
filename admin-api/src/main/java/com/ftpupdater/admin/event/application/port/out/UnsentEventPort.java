package com.ftpupdater.admin.event.application.port.out;

import com.ftpupdater.admin.event.domain.EventCounts;
import com.ftpupdater.admin.event.domain.SentEvent;
import com.ftpupdater.admin.event.domain.UnsentEvent;
import com.ftpupdater.admin.event.domain.UnsentKind;

import java.time.Instant;
import java.util.List;

/**
 * [출력 포트] 이벤트 줄 (DB 의 event_waiting, event_history).
 * 바꾸는 메서드는 바꾼 이벤트의 파일 경로를 돌려줍니다. (변경 기록에 적으려고) 보내는 중인 것은 건너뜁니다.
 */
public interface UnsentEventPort {

    EventCounts count(long targetId);

    List<UnsentEvent> findUnsent(long targetId, UnsentKind kind, Instant afterTime, Long afterId, int size);

    List<SentEvent> findSent(long targetId, Instant beforeTime, Long beforeId, int size);

    List<String> resend(long targetId, List<Long> eventIds, Instant now);

    List<String> resendStopped(long targetId, int limit, Instant now);

    List<String> delete(long targetId, List<Long> eventIds);

    List<String> deleteAll(long targetId, UnsentKind kind, int limit);
}
