package com.ftpupdater.api.upload.application.port.in;

/** 없는 저장소 점검 작업 번호 */
public class StorageScanNotFoundException extends RuntimeException {

    public StorageScanNotFoundException(long scanId) {
        super("저장소 점검 작업을 찾을 수 없습니다: " + scanId);
    }
}
