package com.ftpupdater.api.user.application.port.out;

import com.ftpupdater.api.user.domain.User;

import java.time.Instant;

/**
 * [출력 포트] 사용자 저장.
 */
public interface SaveUserPort {

    User save(User user);

    /**
     * 마지막 로그인 시각만 바꿉니다.
     * 사용자 전체를 다시 저장하지 않는 이유: 로그인하는 사이에 관리자가 계정을 비활성화하거나 비밀번호를 초기화하면,
     * 읽어 둔 예전 값으로 그 변경을 되돌려 버릴 수 있습니다.
     */
    void saveLastLogin(Long userId, Instant at);
}
