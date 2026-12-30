package com.ftpupdater.api.auth.application.port.in;

/** 교환권이나 신분증(id_token)이 맞지 않아 누구인지 확인하지 못함. 자세한 이유는 서버 로그에만 남깁니다. */
public class IdpLoginFailedException extends RuntimeException {

    public IdpLoginFailedException() {
        super("로그인을 확인하지 못했습니다. 다시 로그인하세요.");
    }
}
