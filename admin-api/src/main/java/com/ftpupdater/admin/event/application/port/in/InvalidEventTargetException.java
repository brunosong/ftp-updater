package com.ftpupdater.admin.event.application.port.in;

/** 설정이 잘못됨 (모르는 빈칸, 깨진 JSON 등) → 400 */
public class InvalidEventTargetException extends RuntimeException {

    public InvalidEventTargetException(String message) {
        super(message);
    }
}
