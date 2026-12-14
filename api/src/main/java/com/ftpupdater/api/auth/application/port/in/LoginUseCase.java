package com.ftpupdater.api.auth.application.port.in;

/**
 * [입력 포트] 로그인.
 * 아이디/비밀번호가 맞으면 토큰을 돌려주고, 틀리면 LoginFailedException 을 던집니다.
 */
public interface LoginUseCase {

    LoginResult login(LoginCommand command);
}
