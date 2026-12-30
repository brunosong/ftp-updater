package com.ftpupdater.api.auth.application.port.in;

/**
 * [입력 포트] IdP(로그인 서버)로 로그인. (docs/로그인 방식.md)
 */
public interface IdpLoginUseCase {

    /** 프로그램이 브라우저로 IdP 로그인 페이지를 열 때 필요한 값 */
    IdpLoginPage getLoginPage();

    /**
     * 교환권으로 누구인지 확인하고 우리 토큰을 돌려줍니다.
     * 확인할 수 없으면 IdpLoginFailedException, IdP 에 연결할 수 없으면 IdpUnavailableException
     */
    LoginResult login(IdpLoginCommand command);

    /**
     * @param authorizationEndpoint 로그인 페이지 주소
     * @param endSessionEndpoint    로그아웃 페이지 주소
     * @param clientId              IdP 에 등록한 우리 프로그램의 번호 (비밀이 아님)
     */
    record IdpLoginPage(String authorizationEndpoint, String endSessionEndpoint, String clientId) {
    }
}
