package com.ftpupdater.api.auth.adapter.in.web;

import com.ftpupdater.api.auth.application.port.in.IdpLoginCommand;
import com.ftpupdater.api.auth.application.port.in.IdpLoginUseCase;
import com.ftpupdater.api.auth.application.port.in.IdpLoginUseCase.IdpLoginPage;
import com.ftpupdater.api.auth.application.port.in.LoginResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * [입력 어댑터] IdP(로그인 서버)로 로그인. 둘 다 토큰 없이 부를 수 있습니다. (docs/로그인 방식.md)
 *
 *   GET  /api/auth/idp        브라우저로 IdP 로그인 페이지를 열 때 필요한 값
 *   POST /api/auth/idp-login  IdP 에서 받은 교환권을 내고 우리 토큰 받기
 */
@RestController
class IdpLoginController {

    private final IdpLoginUseCase idpLoginUseCase;

    IdpLoginController(IdpLoginUseCase idpLoginUseCase) {
        this.idpLoginUseCase = idpLoginUseCase;
    }

    @GetMapping("/api/auth/idp")
    IdpLoginPage getLoginPage() {
        return idpLoginUseCase.getLoginPage();
    }

    @PostMapping("/api/auth/idp-login")
    LoginResponse login(@Valid @RequestBody IdpLoginRequest request) {
        IdpLoginCommand command = new IdpLoginCommand(
                request.code(), request.codeVerifier(), request.nonce(), request.redirectUri());
        LoginResult result = idpLoginUseCase.login(command);
        return new LoginResponse(result.accessToken(), "Bearer", result.expiresAt(),
                result.username(), result.displayName(), result.admin());
    }
}
