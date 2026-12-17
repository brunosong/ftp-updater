package com.ftpupdater.api.user.application.port.in;

/**
 * [입력 포트] 최초 관리자 계정 준비.
 *   - 사용자가 한 명도 없으면 최초 관리자 계정을 만듭니다.
 *   - 그 계정이 이미 있는데 관리자 표시가 없으면 붙입니다. (관리자 구분이 생기기 전에 만든 DB 를 위해)
 * (사용자 모듈 안에서만 쓰는 유스케이스라서 공개 패키지가 아닌 이곳에 둡니다)
 */
public interface CreateInitialAdminUseCase {

    void prepareInitialAdmin(String username, String rawPassword, String displayName);
}
