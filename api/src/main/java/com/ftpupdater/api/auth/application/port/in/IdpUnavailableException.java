package com.ftpupdater.api.auth.application.port.in;

/** IdP(로그인 서버)에 연결할 수 없거나 설정이 잘못됨. 자세한 이유는 서버 로그에만 남깁니다. */
public class IdpUnavailableException extends RuntimeException {

    public IdpUnavailableException() {
        super("로그인 서버에 연결할 수 없습니다. 잠시 후 다시 시도하세요.");
    }
}
