package com.ftpupdater.api.user.application.port.in;

/**
 * [입력 포트] 사용자가 한 명도 없을 때 최초 관리자 계정을 만듭니다.
 * (사용자 모듈 안에서만 쓰는 유스케이스라서 공개 패키지가 아닌 이곳에 둡니다)
 */
public interface CreateInitialAdminUseCase {

    /** @return 새로 만들었으면 true, 이미 사용자가 있어서 건너뛰었으면 false */
    boolean createIfNoUsers(String username, String rawPassword, String displayName);
}
