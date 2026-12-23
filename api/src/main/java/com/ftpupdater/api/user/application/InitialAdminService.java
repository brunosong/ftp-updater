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

    /** 쓸 수 있는 관리자가 한 명도 없으면 최초 관리자 계정에 관리자 표시를 붙입니다.
     *  관리자가 있으면 그대로 둡니다. 관리자 페이지에서 뺀 관리자 역할이 서버를 다시 켤 때 되살아나지 않게 하려는 것입니다. */
    private void markAsAdminIfNeeded(String username) {
        Optional<User> found = loadUserPort.findByUsername(username);
        if (found.isEmpty() || loadUserPort.existsActiveAdmin()) {
            return;
        }
        User user = found.get();
        user.makeAdmin();
        saveUserPort.save(user);
        log.warn("최초 관리자 계정 '{}'에 관리자 표시를 붙였습니다.", username);
    }
}
