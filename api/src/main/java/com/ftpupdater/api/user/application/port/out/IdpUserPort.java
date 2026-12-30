package com.ftpupdater.api.user.application.port.out;

import com.ftpupdater.api.user.IdpUser;
import com.ftpupdater.api.user.domain.User;

import java.time.Instant;
import java.util.Optional;

/**
 * [출력 포트] IdP 로 로그인하는 사용자를 찾고 저장하기.
 */
public interface IdpUserPort {

    Optional<User> findByIdpUser(IdpUser idpUser);

    /**
     * 새 사용자로 등록합니다. 같은 사람이나 같은 아이디(username)가 이미 있으면 아무것도 하지 않습니다.
     * 같은 사람이 동시에 두 번 처음 로그인해도 오류 없이 한 줄만 생기게 하려는 것입니다.
     */
    void insertIfAbsent(IdpUser idpUser, String username, String displayName, boolean admin, Instant createdAt);

    /** 이름과 마지막 로그인 시각만 바꿉니다. (전체를 저장하지 않는 이유는 SaveUserPort.saveLastLogin 과 같음) */
    void saveLogin(Long userId, String displayName, Instant at);
}
