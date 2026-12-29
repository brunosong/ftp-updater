package com.ftpupdater.api.event.application.port.out;

import com.ftpupdater.api.event.domain.NewEvent;

import java.util.List;

/**
 * [출력 포트] 보낼 이벤트(DB 의 event_waiting) 넣기.
 */
public interface SaveEventPort {

    /** 보낼 이벤트를 "기다리는 중"으로 넣습니다. 부르는 쪽의 트랜잭션에 함께 묶입니다. */
    void saveAll(List<NewEvent> events);
}
