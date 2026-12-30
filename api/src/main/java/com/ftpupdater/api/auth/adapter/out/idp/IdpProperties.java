package com.ftpupdater.api.auth.adapter.out.idp;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * application.yml 의 app.idp 설정값.
 *
 * @param issuer       IdP 주소. 이 주소의 안내 문서에서 로그인·교환·공개키 주소를 읽습니다. 비어 있으면 IdP 로그인을 쓸 수 없음
 * @param clientId     IdP 에 등록한 우리 프로그램의 번호
 * @param clientSecret 비밀값. 교환하러 온 쪽이 진짜 우리 서버라는 증명
 */
@ConfigurationProperties("app.idp")
record IdpProperties(String issuer, String clientId, String clientSecret) {
}
