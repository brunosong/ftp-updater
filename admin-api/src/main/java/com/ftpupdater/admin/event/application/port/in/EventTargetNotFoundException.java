package com.ftpupdater.admin.event.application.port.in;

/** 보낼 곳이 없음 → 404 */
public class EventTargetNotFoundException extends RuntimeException {

    public EventTargetNotFoundException(String message) {
        super(message);
    }
}
