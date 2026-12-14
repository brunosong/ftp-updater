package com.ftpupdater.api.auth.adapter.in.web;

import java.time.Instant;

/** 로그인 성공 응답 본문 (JSON) */
record LoginResponse(
        String accessToken,
        String tokenType,
        Instant expiresAt,
        String username,
        String displayName) {
}
