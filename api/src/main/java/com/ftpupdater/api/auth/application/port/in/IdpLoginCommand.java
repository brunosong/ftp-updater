package com.ftpupdater.api.auth.application.port.in;

/**
 * IdP 로그인 유스케이스에 넘기는 입력값. 모두 프로그램이 로그인을 시작할 때 만들었거나 IdP 에서 돌려받은 값입니다.
 *
 * @param code         IdP 가 준 일회용 교환권
 * @param codeVerifier 로그인을 시작할 때 만든 비밀 난수의 원본 (PKCE)
 * @param nonce        로그인을 시작할 때 만든 값. 신분증(id_token)이 이번 로그인의 것인지 확인할 때 씀
 * @param redirectUri  교환권을 받은 주소. IdP 가 시작할 때의 주소와 같은지 확인함
 */
public record IdpLoginCommand(String code, String codeVerifier, String nonce, String redirectUri) {
}
