package com.ftpupdater.api.auth.adapter.in.web;

/** GET /api/auth/me 응답: 지금 토큰의 주인이 누구인지, 관리자인지 */
record MeResponse(String username, String displayName, boolean admin) {
}
