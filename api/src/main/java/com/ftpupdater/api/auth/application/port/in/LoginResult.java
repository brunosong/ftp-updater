package com.ftpupdater.api.auth.application.port.in;

import java.time.Instant;

/** 로그인 유스케이스의 결과 */
public record LoginResult(String accessToken, Instant expiresAt, String username, String displayName, boolean admin) {
}
