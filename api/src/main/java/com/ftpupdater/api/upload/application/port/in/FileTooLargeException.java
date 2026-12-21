package com.ftpupdater.api.upload.application.port.in;

/** 한 번에 올릴 수 있는 크기보다 큰 파일 */
public class FileTooLargeException extends RuntimeException {

    public FileTooLargeException(String message) {
        super(message);
    }
}
