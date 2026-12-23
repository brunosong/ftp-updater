package com.ftpupdater.admin.auth.config;

import com.ftpupdater.admin.user.LoginCheck;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * 서명과 만료가 맞는 토큰이라도, 계정이 비활성화됐거나 비밀번호가 초기화됐으면 거부합니다. (401)
 * 토큰의 ver(로그인 번호)를 DB 의 지금 번호와 견줍니다. ver 이 없는 예전 토큰도 거부합니다. (다시 로그인하면 됨)
 */
class LoginStillValidValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error NOT_VALID =
            new OAuth2Error("invalid_token", "더 이상 쓸 수 없는 로그인입니다.", null);

    private final LoginCheck loginCheck;

    LoginStillValidValidator(LoginCheck loginCheck) {
        this.loginCheck = loginCheck;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        Object loginVersion = jwt.getClaim("ver");
        if (!(loginVersion instanceof Number number)) {
            return OAuth2TokenValidatorResult.failure(NOT_VALID);
        }
        if (!loginCheck.isStillValid(jwt.getSubject(), number.intValue())) {
            return OAuth2TokenValidatorResult.failure(NOT_VALID);
        }
        return OAuth2TokenValidatorResult.success();
    }
}
