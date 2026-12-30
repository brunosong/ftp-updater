package com.ftpupdater.api.auth.application.port.out;

import com.ftpupdater.api.auth.application.port.in.IdpLoginCommand;
import com.ftpupdater.api.auth.application.port.in.IdpLoginUseCase.IdpLoginPage;
import com.ftpupdater.api.user.IdpUser;

/**
 * [출력 포트] IdP(로그인 서버)에 물어보기.
 * 실제로 부르는 코드는 adapter/out/idp 에 있습니다. 오류는 IdpLoginUseCase 의 설명과 같습니다.
 */
public interface IdentityProvider {

    IdpLoginPage getLoginPage();

    /** 교환권을 내고 누구인지 받아옵니다. */
    IdpUser identify(IdpLoginCommand command);
}
