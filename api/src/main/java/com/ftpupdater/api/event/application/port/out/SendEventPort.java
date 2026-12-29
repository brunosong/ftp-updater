package com.ftpupdater.api.event.application.port.out;

import com.ftpupdater.api.event.domain.SendResult;
import com.ftpupdater.api.event.domain.SendTarget;
import com.ftpupdater.api.event.domain.WaitingEvent;

/**
 * [출력 포트] 이벤트 하나를 실제로 보냅니다. (HTTP, adapter/out/http)
 */
public interface SendEventPort {

    /**
     * 빈칸을 채워 한 번 부르고 결과를 돌려줍니다. 실패해도 예외를 던지지 않고 이유를 담아 돌려줍니다.
     *
     * @throws InterruptedException 서버가 꺼지는 중이라 기다리다 멈춤
     */
    SendResult send(SendTarget target, WaitingEvent event) throws InterruptedException;
}
