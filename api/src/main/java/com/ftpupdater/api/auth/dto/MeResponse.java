package com.ftpupdater.api.auth.dto;

/** GET /api/auth/me 응답: 지금 토큰의 주인이 누구인지 */
public record MeResponse(String username, String displayName) {
}
