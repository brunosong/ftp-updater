package com.ftpupdater.api.user.application;

import com.ftpupdater.api.user.application.port.in.CreateInitialAdminUseCase;
import com.ftpupdater.api.user.application.port.out.LoadUserPort;
import com.ftpupdater.api.user.application.port.out.PasswordHasher;
import com.ftpupdater.api.user.application.port.out.SaveUserPort;
import com.ftpupdater.api.user.domain.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * [유스케이스] 최초 관리자 계정 만들기.
 */
@Service
class InitialAdminService implements CreateInitialAdminUseCase {

    private static final Logger log = LoggerFactory.getLogger(InitialAdminService.class);

    private final LoadUserPort loadUserPort;
    private final SaveUserPort saveUserPort;
    private final PasswordHasher passwordHasher;

    InitialAdminService(LoadUserPort loadUserPort, SaveUserPort saveUserPort, PasswordHasher passwordHasher) {
        this.loadUserPort = loadUserPort;
        this.saveUserPort = saveUserPort;
        this.passwordHasher = passwordHasher;
    }

    @Override
    @Transactional
    public boolean createIfNoUsers(String username, String rawPassword, String displayName) {
        long count = loadUserPort.countUsers();
        if (count > 0) {
            log.debug("사용자가 이미 {}명 있어서 최초 관리자를 만들지 않습니다.", count);
            return false;
        }
        saveUserPort.save(User.create(username, passwordHasher.hash(rawPassword), displayName, Instant.now()));
        log.warn("사용자가 없어서 최초 관리자 계정 '{}'을(를) 만들었습니다. 비밀번호를 꼭 바꾸세요.", username);
        return true;
    }
}
