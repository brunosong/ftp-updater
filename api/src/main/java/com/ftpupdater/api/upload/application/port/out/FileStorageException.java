package com.ftpupdater.api.upload.application.port.out;

/** 파일 저장소(SFTP 등)에 저장하지 못했을 때. 메시지는 업로드 기록의 실패 이유로도 남습니다. */
public class FileStorageException extends RuntimeException {

    public FileStorageException(String message) {
        super(message);
    }

    public FileStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
