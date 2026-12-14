package com.ftpupdater.api.user.application.port.out;

import com.ftpupdater.api.user.domain.User;

/**
 * [출력 포트] 사용자 저장.
 */
public interface SaveUserPort {

    User save(User user);
}
