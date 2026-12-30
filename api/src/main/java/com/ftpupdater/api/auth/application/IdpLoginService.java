package com.ftpupdater.api.auth.application;

import com.ftpupdater.api.auth.application.port.in.IdpLoginCommand;
import com.ftpupdater.api.auth.application.port.in.IdpLoginUseCase;
import com.ftpupdater.api.auth.application.port.in.LoginResult;
import com.ftpupdater.api.auth.application.port.out.IdentityProvider;
import com.ftpupdater.api.auth.application.port.out.TokenIssuer;
import com.ftpupdater.api.user.AuthenticatedUser;
import com.ftpupdater.api.user.IdpUser;
import com.ftpupdater.api.user.IdpUserLogin;
import org.springframework.stereotype.Service;

/**
 * [유스케이스] IdP 로 로그인.
 *   1) 교환권을 IdP 에 내고 누구인지 확인합니다.
 *   2) user 모듈이 우리 쪽 사용자를 찾거나 새로 등록합니다.
 *   3) 우리 토큰을 만들어 돌려줍니다. IdP 의 토큰은 저장하지 않습니다.
 *
 * 여기에는 @Transactional 을 붙이지 않습니다. IdP 의 답을 기다리는 동안 DB 접속을 잡고 있지 않으려는 것입니다.
 */
@Service
class IdpLoginService implements IdpLoginUseCase {

    private final IdentityProvider identityProvider;
    private final IdpUserLogin idpUserLogin; // user 모듈의 공개 포트
    private final TokenIssuer tokenIssuer;

    IdpLoginService(IdentityProvider identityProvider, IdpUserLogin idpUserLogin, TokenIssuer tokenIssuer) {
        this.identityProvider = identityProvider;
        this.idpUserLogin = idpUserLogin;
        this.tokenIssuer = tokenIssuer;
    }

    @Override
    public IdpLoginPage getLoginPage() {
        return identityProvider.getLoginPage();
    }

    @Override
    public LoginResult login(IdpLoginCommand command) {
        IdpUser idpUser = identityProvider.identify(command);
        AuthenticatedUser user = idpUserLogin.logIn(idpUser);
        TokenIssuer.IssuedToken token = tokenIssuer.issue(user);
        return new LoginResult(token.value(), token.expiresAt(), user.username(), user.displayName(), user.admin());
    }
}
