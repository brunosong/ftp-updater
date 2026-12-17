package com.ftpupdater.api.auth.adapter.in.web;

import com.ftpupdater.api.auth.application.port.in.LoginCommand;
import com.ftpupdater.api.auth.application.port.in.LoginResult;
import com.ftpupdater.api.auth.application.port.in.LoginUseCase;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * [입력 어댑터] HTTP 요청을 받아 유스케이스를 부릅니다.
 * 여기서는 "HTTP ↔ 유스케이스 입력/결과" 변환만 하고, 업무 로직은 넣지 않습니다.
 */
@RestController
@RequestMapping("/api/auth")
class AuthController {

    private final LoginUseCase loginUseCase;

    AuthController(LoginUseCase loginUseCase) {
        this.loginUseCase = loginUseCase;
    }

    /** 로그인: 아이디/비밀번호를 받아 토큰을 돌려줍니다. (토큰 없이 호출 가능) */
    @PostMapping("/login")
    LoginResponse login(@Valid @RequestBody LoginRequest request) {
        LoginResult result = loginUseCase.login(new LoginCommand(request.username(), request.password()));
        return new LoginResponse(result.accessToken(), "Bearer", result.expiresAt(),
                result.username(), result.displayName(), result.admin());
    }

    /** 내 정보: 토큰이 올바른지 확인할 때 씁니다. (토큰 필요) */
    @GetMapping("/me")
    MeResponse me(@AuthenticationPrincipal Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        boolean admin = roles != null && roles.contains("ADMIN");
        return new MeResponse(jwt.getSubject(), jwt.getClaimAsString("name"), admin);
    }
}
