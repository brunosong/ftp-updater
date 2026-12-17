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
import java.util.Optional;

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
    public void prepareInitialAdmin(String username, String rawPassword, String displayName) {
        long count = loadUserPort.countUsers();
        if (count == 0) {
            saveUserPort.save(User.create(username, passwordHasher.hash(rawPassword), displayName, true, Instant.now()));
            log.warn("사용자가 없어서 최초 관리자 계정 '{}'을(를) 만들었습니다. 비밀번호를 꼭 바꾸세요.", username);
            return;
        }
        markAsAdminIfNeeded(username);
    }

    /** 최초 관리자 계정이 이미 있는데 관리자 표시가 없으면 붙입니다. */
    private void markAsAdminIfNeeded(String username) {
        Optional<User> found = loadUserPort.findByUsername(username);
        if (found.isEmpty() || found.get().isAdmin()) {
            return;
        }
        User user = found.get();
        user.makeAdmin();
        saveUserPort.save(user);
        log.warn("최초 관리자 계정 '{}'에 관리자 표시를 붙였습니다.", username);
    }
}
