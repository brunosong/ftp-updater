package com.ftpupdater.api.upload.application.port.out;

/** 파일 저장소(SFTP)에 저장하거나, 읽거나, 지우지 못했을 때. */
public class FileStorageException extends RuntimeException {

    public FileStorageException(String message) {
        super(message);
    }

    public FileStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
