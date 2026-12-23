/**
 * [공통 모듈]
 * 여러 모듈이 같이 쓰는 것을 모아둔 곳입니다. (오류 응답 형식, 요청 로그, 바꾸는 관리자)
 * OPEN 모듈이라서 다른 모듈이 안쪽 패키지까지 자유롭게 쓸 수 있습니다.
 * 업무 로직은 여기에 넣지 마세요.
 */
@ApplicationModule(displayName = "공통", type = ApplicationModule.Type.OPEN)
package com.ftpupdater.admin.common;

import org.springframework.modulith.ApplicationModule;
