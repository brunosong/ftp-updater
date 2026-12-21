package com.ftpupdater.api.upload.application.port.in;

/** 끝나지 않은 저장소 점검이 이미 있을 때. 한 번에 한 작업만 합니다. */
public class StorageScanAlreadyRunningException extends RuntimeException {

    public StorageScanAlreadyRunningException() {
        super("이미 진행 중인 저장소 점검이 있습니다. 끝난 뒤에 다시 시작해 주세요.");
    }
}
