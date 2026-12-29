package com.ftpupdater.admin.event.application.port.in;

/** 지금 상태로는 할 수 없음 (같은 이름, 그사이 다른 관리자가 고침) → 409 */
public class EventTargetConflictException extends RuntimeException {

    public EventTargetConflictException(String message) {
        super(message);
    }
}
