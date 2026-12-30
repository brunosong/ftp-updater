/**
 * [인증 모듈]
 * 로그인 요청을 받아 토큰(JWT)을 발급하고, API 보안 규칙을 정합니다.
 *
 * 다른 모듈 사용: user 모듈의 공개 포트(UserAuthentication)로 아이디/비밀번호를 확인하고,
 *   요청마다 LoginCheck 로 비활성화된 계정의 토큰을 막습니다.
 *   IdP 로 로그인할 때는 IdpUserLogin 으로 우리 쪽 사용자를 찾거나 등록합니다.
 *
 * 안쪽 구조 (헥사고날):
 *   application/  유스케이스(로그인) 구현 + 포트 정의
 *   adapter/in/web/   HTTP 요청 → 유스케이스 (AuthController)
 *   adapter/out/jwt/  유스케이스 → 토큰 만들기 (JwtTokenIssuer)
 *   adapter/out/idp/  유스케이스 → IdP(로그인 서버)에 누구인지 물어보기 (OidcIdentityProvider)
 *   config/       스프링 보안 설정
 */
@ApplicationModule(displayName = "인증", allowedDependencies = {"user", "common"})
package com.ftpupdater.api.auth;

import org.springframework.modulith.ApplicationModule;
