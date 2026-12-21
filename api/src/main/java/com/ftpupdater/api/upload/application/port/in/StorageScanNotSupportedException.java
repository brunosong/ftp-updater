package com.ftpupdater.api.upload.application.port.in;

/** 이 저장소·DB 에서는 저장소 점검을 할 수 없을 때 (예: 저장소가 SFTP, DB 정렬 규칙이 C 가 아님) */
public class StorageScanNotSupportedException extends RuntimeException {

    public StorageScanNotSupportedException(String message) {
        super(message);
    }
}
