package com.ftpupdater.api.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** POST /api/auth/login 요청 본문 */
public record LoginRequest(
        @NotBlank(message = "아이디를 입력하세요.") String username,
        @NotBlank(message = "비밀번호를 입력하세요.") String password) {
}
