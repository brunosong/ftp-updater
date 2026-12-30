/**
 * [사용자 모듈]
 * 사용자 계정을 저장하고, 아이디/비밀번호가 맞는지 확인합니다.
 *
 * 다른 모듈에 공개하는 것 (이 패키지 바로 아래):
 *   - UserAuthentication : 아이디/비밀번호 확인 (입력 포트)
 *   - IdpUserLogin       : IdP 가 확인해 준 사람을 우리 쪽 사용자로 (입력 포트)
 *   - LoginCheck         : 받은 토큰을 지금도 써도 되는지 (입력 포트)
 *   - AuthenticatedUser  : 확인된 사용자 정보
 *
 * 안쪽 구조 (헥사고날):
 *   domain/       순수 업무 규칙 (스프링, DB를 모름)
 *   application/  유스케이스 구현 + 포트(인터페이스) 정의
 *   adapter/in/   바깥 → 안 (서버 시작 시 관리자 생성)
 *   adapter/out/  안 → 바깥 (DB 저장, 비밀번호 암호화)
 */
@ApplicationModule(displayName = "사용자", allowedDependencies = {})
package com.ftpupdater.api.user;

import org.springframework.modulith.ApplicationModule;
