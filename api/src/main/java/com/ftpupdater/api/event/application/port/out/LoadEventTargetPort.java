package com.ftpupdater.api.event.application.port.out;

import com.ftpupdater.api.event.domain.EventTarget;
import com.ftpupdater.api.event.domain.SendTarget;

import java.util.List;
import java.util.Optional;

/**
 * [출력 포트] 보낼 곳(DB 의 event_target) 읽기.
 */
public interface LoadEventTargetPort {

    /** 등록된 모든 곳. 꺼 둔 곳도 들어 있습니다. (꺼도 이벤트는 쌓아 두고, 켜면 이어서 보냄) */
    List<EventTarget> findAll();

    /** 켜 둔 곳의 번호 */
    List<Long> findEnabledIds();

    /** 보낼 곳 하나의 주소, 본문 모양, 헤더. 없는 번호면 비어 있음 */
    Optional<SendTarget> findSendTarget(long targetId);
}
