package com.ftpupdater.api.upload.application.port.in;

/** 옮길 수 없는 요청 (맨 위 폴더를 옮기려 함, 이미 그 폴더에 있음, 폴더를 자기 안으로 옮기려 함) */
public class InvalidMoveException extends RuntimeException {

    public InvalidMoveException(String message) {
        super(message);
    }
}
