/**
 * [사용자 모듈]
 * 관리자가 사용자 계정을 관리합니다. (지금은 목록 보기)
 *
 * 안쪽 구조 (헥사고날):
 *   domain/       순수 업무 규칙 (스프링, DB를 모름)
 *   application/  유스케이스 구현 + 포트(인터페이스) 정의
 *   adapter/in/   바깥 → 안 (HTTP 요청)
 *   adapter/out/  안 → 바깥 (DB)
 */
@ApplicationModule(displayName = "사용자", allowedDependencies = {"common"})
package com.ftpupdater.admin.user;

import org.springframework.modulith.ApplicationModule;
