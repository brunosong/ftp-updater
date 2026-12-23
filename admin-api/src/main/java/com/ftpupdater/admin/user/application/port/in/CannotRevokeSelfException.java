package com.ftpupdater.admin.user.application.port.in;

/** 자기를 관리자에서 빼려 함. 관리자가 한 명도 남지 않는 일을 막습니다. */
public class CannotRevokeSelfException extends RuntimeException {

    public CannotRevokeSelfException() {
        super("자기 자신은 관리자에서 뺄 수 없습니다. 다른 관리자에게 부탁하세요.");
    }
}
