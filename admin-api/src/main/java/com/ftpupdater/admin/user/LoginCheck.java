package com.ftpupdater.admin.user;

/**
 * [사용자 모듈의 공개 입력 포트]
 * api 서버에서 받은 토큰을 지금도 써도 되는지 확인합니다. (auth 모듈이 요청마다 부름)
 */
public interface LoginCheck {

    /**
     * 계정이 있고, 비활성이 아니고, 로그인 번호가 토큰의 것과 같으면 true.
     * 비활성화하거나 비밀번호를 초기화하면 번호가 올라가서, 전에 받은 토큰은 false 가 됩니다.
     * 관리자인지는 여기서 보지 않습니다. 토큰의 roles 로 SecurityConfig 가 막습니다. (관리자가 아니면 403)
     * 그래서 관리자 표시를 바꿀 때도 꼭 로그인 번호를 올립니다. (토큰에 든 예전 역할을 막음)
     */
    boolean isStillValid(String username, int loginVersion);
}
