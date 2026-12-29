package com.ftpupdater.api.event.application.port.in;

/**
 * [입력 포트] 쌓인 이벤트를 보내기 시작합니다.
 */
public interface SendEventsUseCase {

    /** 보낼 것이 있는 곳마다 보내기를 시작하고 바로 돌아옵니다. 보내는 일은 뒤에서 이어집니다. */
    void startSending();
}
