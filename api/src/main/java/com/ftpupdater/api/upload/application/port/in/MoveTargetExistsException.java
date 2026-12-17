package com.ftpupdater.api.upload.application.port.in;

/** 옮길 곳에 같은 이름의 파일이나 폴더가 이미 있음. 실수로 덮어쓰지 않게 옮기지 않습니다. */
public class MoveTargetExistsException extends RuntimeException {

    public MoveTargetExistsException(String path) {
        super("옮길 곳에 같은 이름이 이미 있습니다: " + path);
    }
}
