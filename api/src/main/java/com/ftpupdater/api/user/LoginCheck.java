package com.ftpupdater.api.user;

/**
 * [사용자 모듈의 공개 입력 포트]
 * 전에 로그인해서 받은 토큰을 지금도 써도 되는지 확인합니다. (auth 모듈이 요청마다 부름)
 */
public interface LoginCheck {

    /**
     * 계정이 있고, 비활성이 아니고, 로그인 번호가 토큰의 것과 같으면 true.
     * 비활성화하거나 비밀번호를 초기화하면 번호가 올라가서, 전에 받은 토큰은 false 가 됩니다.
     */
    boolean isStillValid(String username, int loginVersion);
}
