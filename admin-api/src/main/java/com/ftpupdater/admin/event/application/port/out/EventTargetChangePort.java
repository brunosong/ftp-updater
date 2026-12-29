package com.ftpupdater.admin.event.application.port.out;

import com.ftpupdater.admin.event.domain.EventTargetChange;

import java.util.List;

/** [출력 포트] 보낼 곳 변경 기록. 남기고 읽기만 합니다. */
public interface EventTargetChangePort {

    void save(EventTargetChange change);

    List<EventTargetChange> find(Long targetId, Long beforeId, int size);
}
