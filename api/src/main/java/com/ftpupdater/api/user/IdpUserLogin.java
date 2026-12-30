package com.ftpupdater.api.user;

/**
 * [사용자 모듈의 공개 입력 포트]
 * IdP 가 확인해 준 사람을 우리 쪽 사용자로 바꿉니다. (auth 모듈이 로그인할 때 부름)
 */
public interface IdpUserLogin {

    /**
     * 처음 온 사람이면 등록하고(폴더 권한 없음), 온 적이 있으면 그 사용자를 돌려줍니다.
     * 이름은 IdP 의 것으로 맞추고, 마지막 로그인 시각도 남깁니다.
     * 비활성 계정이거나 등록할 수 없는 사람이면 IdpUserRejectedException
     */
    AuthenticatedUser logIn(IdpUser idpUser);
}
