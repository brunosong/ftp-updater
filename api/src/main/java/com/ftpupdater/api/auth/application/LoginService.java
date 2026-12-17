package com.ftpupdater.api.auth.application;

import com.ftpupdater.api.auth.application.port.in.LoginCommand;
import com.ftpupdater.api.auth.application.port.in.LoginFailedException;
import com.ftpupdater.api.auth.application.port.in.LoginResult;
import com.ftpupdater.api.auth.application.port.in.LoginUseCase;
import com.ftpupdater.api.auth.application.port.out.TokenIssuer;
import com.ftpupdater.api.user.AuthenticatedUser;
import com.ftpupdater.api.user.UserAuthentication;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * [유스케이스] 로그인.
 *   1) user 모듈에 아이디/비밀번호 확인을 맡기고
 *   2) 맞으면 토큰을 만들어 돌려줍니다.
 */
@Service
class LoginService implements LoginUseCase {

    private static final Logger log = LoggerFactory.getLogger(LoginService.class);

    private final UserAuthentication userAuthentication; // user 모듈의 공개 포트
    private final TokenIssuer tokenIssuer;               // 출력 포트

    LoginService(UserAuthentication userAuthentication, TokenIssuer tokenIssuer) {
        this.userAuthentication = userAuthentication;
        this.tokenIssuer = tokenIssuer;
    }

    @Override
    public LoginResult login(LoginCommand command) {
        AuthenticatedUser user = userAuthentication
                .authenticate(command.username(), command.password())
                .orElseThrow(LoginFailedException::new);

        TokenIssuer.IssuedToken token = tokenIssuer.issue(user);
        log.debug("토큰 발급: {} (만료 {})", user.username(), token.expiresAt());
        return new LoginResult(token.value(), token.expiresAt(), user.username(), user.displayName(), user.admin());
    }
}
