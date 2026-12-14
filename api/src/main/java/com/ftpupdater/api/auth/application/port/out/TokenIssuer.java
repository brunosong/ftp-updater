package com.ftpupdater.api.auth.application.port.out;

import com.ftpupdater.api.user.AuthenticatedUser;

import java.time.Instant;

/**
 * [출력 포트] 로그인한 사용자에게 줄 토큰 만들기.
 * 실제 구현(JWT)은 adapter/out/jwt 에 있습니다.
 */
public interface TokenIssuer {

    IssuedToken issue(AuthenticatedUser user);

    record IssuedToken(String value, Instant expiresAt) {
    }
}
