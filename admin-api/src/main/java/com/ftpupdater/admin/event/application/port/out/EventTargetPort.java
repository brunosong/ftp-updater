package com.ftpupdater.admin.event.application.port.out;

import com.ftpupdater.admin.event.domain.EventTarget;
import com.ftpupdater.admin.event.domain.EventTargetSettings;
import com.ftpupdater.admin.event.domain.EventTargetSummary;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** [출력 포트] 보낼 곳 (DB 의 event_target, event_target_header) */
public interface EventTargetPort {

    List<EventTargetSummary> findSummaries(String afterName, int size);

    Optional<EventTarget> find(long targetId);

    /** 읽으면서 잠급니다. 트랜잭션이 끝날 때까지 다른 관리자는 기다립니다. */
    Optional<EventTarget> lock(long targetId);

    /**
     * 꺼진 채로 넣습니다. 비밀 헤더의 값은 이미 암호화되어 있어야 합니다.
     *
     * @return 새 번호. 같은 이름이 있으면 비어 있음
     */
    Optional<Long> insert(EventTargetSettings settings, Instant now);

    /** 헤더의 값이 null 이면 저장된 값을 그대로 둡니다. @return 같은 이름의 다른 곳이 있으면 false */
    boolean update(long targetId, EventTargetSettings settings, Instant now);

    void updateEnabled(long targetId, boolean enabled, Instant now);
}
