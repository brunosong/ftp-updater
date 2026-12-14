package com.ftpupdater.api.auth.application.port.in;

/** 로그인 실패. 아이디가 없든 비밀번호가 틀렸든 같은 메시지를 씁니다. */
public class LoginFailedException extends RuntimeException {

    public LoginFailedException() {
        super("아이디 또는 비밀번호가 올바르지 않습니다.");
    }
}
