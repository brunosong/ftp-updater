package com.ftpupdater.api.user.application.port.out;

import com.ftpupdater.api.user.domain.User;

import java.util.Optional;

/**
 * [출력 포트] 사용자 읽기.
 * 실제로 DB에서 읽는 코드는 adapter/out/persistence 에 있습니다.
 * 애플리케이션 계층은 "어떻게" 읽는지(JPA인지, 다른 DB인지) 모릅니다.
 */
public interface LoadUserPort {

    Optional<User> findByUsername(String username);

    long countUsers();

    /** 비활성이 아닌 관리자가 한 명이라도 있나 */
    boolean existsActiveAdmin();
}
