package com.ftpupdater.api.event.application.port.in;

import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.event.domain.SendResult;

/**
 * [입력 포트] 시험 보내기: 가짜 이벤트 하나를 지금 바로 보내 보고 결과를 돌려줍니다. 꺼 둔 곳에도 보낼 수 있습니다.
 */
public interface TestEventTargetUseCase {

    /**
     * @throws EventTargetNotFoundException 없는 번호
     * @throws InterruptedException         서버가 꺼지는 중
     */
    SendResult sendTest(Requester requester, long targetId) throws InterruptedException;
}
