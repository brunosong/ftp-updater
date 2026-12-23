package com.ftpupdater.api.user.application.port.in;

/**
 * [입력 포트] 최초 관리자 계정 준비.
 *   - 사용자가 한 명도 없으면 최초 관리자 계정을 만듭니다.
 *   - 쓸 수 있는 관리자가 한 명도 없으면 그 계정에 관리자 표시를 붙입니다. (아무도 관리할 수 없게 되는 일을 막음)
 * (사용자 모듈 안에서만 쓰는 유스케이스라서 공개 패키지가 아닌 이곳에 둡니다)
 */
public interface CreateInitialAdminUseCase {

    void prepareInitialAdmin(String username, String rawPassword, String displayName);
}
