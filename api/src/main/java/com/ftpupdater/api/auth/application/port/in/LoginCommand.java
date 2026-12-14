package com.ftpupdater.api.auth.application.port.in;

/** 로그인 유스케이스에 넘기는 입력값 */
public record LoginCommand(String username, String password) {
}
