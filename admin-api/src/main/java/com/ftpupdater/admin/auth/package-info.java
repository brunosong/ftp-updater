/**
 * [인증 모듈]
 * 요청에 붙어 온 토큰을 확인하고, 관리자가 아니면 막습니다.
 * 로그인(토큰 만들기)은 여기에 없습니다. api 서버의 /api/auth/login 이 합니다.
 */
@ApplicationModule(displayName = "인증", allowedDependencies = {})
package com.ftpupdater.admin.auth;

import org.springframework.modulith.ApplicationModule;
