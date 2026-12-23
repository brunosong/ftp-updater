/**
 * [사용자 모듈]
 * 관리자가 사용자 계정을 관리합니다. (목록, 추가, 비활성화·활성화, 비밀번호 초기화, 변경 기록)
 *
 * 다른 모듈에 공개하는 것: LoginCheck (받은 토큰을 지금도 써도 되는지)
 *
 * 안쪽 구조 (헥사고날):
 *   domain/       순수 업무 규칙 (스프링, DB를 모름)
 *   application/  유스케이스 구현 + 포트(인터페이스) 정의
 *   adapter/in/   바깥 → 안 (HTTP 요청)
 *   adapter/out/  안 → 바깥 (DB, 비밀번호 암호화)
 */
@ApplicationModule(displayName = "사용자", allowedDependencies = {"common"})
package com.ftpupdater.admin.user;

import org.springframework.modulith.ApplicationModule;
