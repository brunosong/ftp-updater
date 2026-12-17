package com.ftpupdater.api.upload.application.port.out;

/**
 * 저장소 접속을 모두 다른 작업이 쓰고 있어서, 기다려도 차례가 오지 않았을 때.
 * 저장소가 고장 난 것이 아니라 바쁜 것이므로, 잠시 후 다시 시도하면 됩니다.
 */
public class StorageBusyException extends FileStorageException {

    public StorageBusyException(String message) {
        super(message);
    }
}
