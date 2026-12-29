package com.ftpupdater.api.event.application.port.out;

import com.ftpupdater.api.event.domain.SendResult;
import com.ftpupdater.api.event.domain.WaitingEvent;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * [출력 포트] 보낼 이벤트(DB 의 event_waiting)를 가져가고, 보낸 결과를 적습니다.
 * 서버가 여러 대여도 같은 이벤트를 두 곳에서 가져가지 않습니다.
 */
public interface EventQueuePort {

    /**
     * 지금 보낼 것을 "보내는 중"으로 바꾸고 가져옵니다.
     * 이곳으로 동시에 보내는 수를 넘지 않게, 그리고 같은 파일의 앞선 이벤트가 남아 있으면 빼고 가져옵니다.
     *
     * @param giveUpAt  이때까지 결과가 안 적히면 보내던 서버가 꺼진 것으로 보고 다른 쪽이 다시 가져감
     */
    List<WaitingEvent> takeDue(long targetId, Instant now, Instant giveUpAt);

    /** 보냈음: 기다리는 표에서 빼고 보낸 이벤트 표에 넣습니다. 이미 다른 쪽이 다시 가져갔으면 아무 일도 하지 않습니다. */
    void markSent(WaitingEvent event, int httpStatus, Instant sentAt);

    /** 못 보냈음: 다시 보낼 시각을 적습니다. nextAttemptAt 이 비어 있으면 멈춥니다. */
    void markFailed(WaitingEvent event, SendResult result, Optional<Instant> nextAttemptAt);
}
