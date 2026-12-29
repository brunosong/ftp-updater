package com.ftpupdater.api.file;

/**
 * 저장소의 옮길 곳에 같은 이름이 이미 있어서, 아무것도 옮기지 않았을 때 던지는 예외.
 * 다른 저장소 오류와 달리 "하나도 옮기지 않은 것"이 확실합니다.
 */
public class StorageTargetExistsException extends FileStorageException {

    public StorageTargetExistsException(String path) {
        super("옮길 곳에 같은 이름이 이미 있습니다: " + path);
    }
}
