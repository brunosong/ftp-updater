package com.ftpupdater.api.upload.application.port.in;

/** 동기화가 이미 진행 중인데 또 요청했을 때. (저장소 전체를 훑는 무거운 작업이라 한 번에 하나만) */
public class SyncAlreadyRunningException extends RuntimeException {

    public SyncAlreadyRunningException() {
        super("저장소 동기화가 이미 진행 중입니다. 끝난 뒤에 다시 시도하세요.");
    }
}
