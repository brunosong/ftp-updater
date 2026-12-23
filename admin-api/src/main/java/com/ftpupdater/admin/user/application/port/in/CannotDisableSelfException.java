package com.ftpupdater.admin.user.application.port.in;

/** 자기 계정을 비활성화하려 함. 관리자가 한 명도 남지 않는 일을 막습니다. */
public class CannotDisableSelfException extends RuntimeException {

    public CannotDisableSelfException() {
        super("자기 계정은 비활성화할 수 없습니다.");
    }
}
