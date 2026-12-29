package com.ftpupdater.api.event.application.port.in;

/** 보낼 곳이 없음 → 404 */
public class EventTargetNotFoundException extends RuntimeException {

    public EventTargetNotFoundException(long targetId) {
        super("보낼 곳을 찾을 수 없습니다. (번호 " + targetId + ")");
    }
}
