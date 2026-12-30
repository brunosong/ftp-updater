package com.ftpupdater.api.user;

/** 신분은 확인됐지만 우리 프로그램에 들어올 수 없는 사람. 메시지는 화면에 그대로 보여줍니다. */
public class IdpUserRejectedException extends RuntimeException {

    public IdpUserRejectedException(String message) {
        super(message);
    }
}
