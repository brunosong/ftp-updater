package com.ftpupdater.api.auth.adapter.in.web;

import jakarta.validation.constraints.NotBlank;

/** POST /api/auth/login 요청 본문 (JSON) */
record LoginRequest(
        @NotBlank(message = "아이디를 입력하세요.") String username,
        @NotBlank(message = "비밀번호를 입력하세요.") String password) {
}
