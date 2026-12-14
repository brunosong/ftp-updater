package com.ftpupdater.api.user;

import java.util.Optional;

/**
 * [사용자 모듈의 공개 입력 포트]
 * 다른 모듈(auth 등)은 사용자 모듈 안쪽을 직접 볼 수 없고, 이 인터페이스로만 사용합니다.
 */
public interface UserAuthentication {

    /**
     * 아이디/비밀번호가 맞고 사용 가능한 계정이면 사용자 정보를 돌려줍니다.
     * 틀리면 빈 값(Optional.empty)을 돌려줍니다. 성공하면 마지막 로그인 시각도 기록합니다.
     */
    Optional<AuthenticatedUser> authenticate(String username, String rawPassword);
}
