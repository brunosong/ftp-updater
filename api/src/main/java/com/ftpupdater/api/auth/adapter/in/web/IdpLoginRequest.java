package com.ftpupdater.api.auth.adapter.in.web;

import jakarta.validation.constraints.NotBlank;

/** POST /api/auth/idp-login 요청 본문 (JSON). 값의 뜻은 IdpLoginCommand 에 있습니다. */
record IdpLoginRequest(
        @NotBlank(message = "code 가 없습니다.") String code,
        @NotBlank(message = "codeVerifier 가 없습니다.") String codeVerifier,
        @NotBlank(message = "nonce 가 없습니다.") String nonce,
        @NotBlank(message = "redirectUri 가 없습니다.") String redirectUri) {
}
