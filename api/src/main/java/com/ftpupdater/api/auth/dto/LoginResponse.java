package com.ftpupdater.api.auth.dto;

import java.time.Instant;

/** 로그인 성공 응답 */
public record LoginResponse(
        String accessToken,
        String tokenType,
        Instant expiresAt,
        String username,
        String displayName) {
}
