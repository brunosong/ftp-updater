package com.ftpupdater.api.user.application;

import com.ftpupdater.api.user.AuthenticatedUser;
import com.ftpupdater.api.user.UserAuthentication;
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
 * [유스케이스] 아이디/비밀번호 확인.
 * 공개 입력 포트(UserAuthentication)를 구현합니다.
 */
@Service
class UserAuthenticationService implements UserAuthentication {

    private static final Logger log = LoggerFactory.getLogger(UserAuthenticationService.class);

    private final LoadUserPort loadUserPort;
    private final SaveUserPort saveUserPort;
    private final PasswordHasher passwordHasher;

    // 없는 아이디로 로그인할 때도 비밀번호 비교 시간을 비슷하게 맞추기 위한 가짜 해시.
    // (응답 속도 차이로 "이 아이디가 존재하는지" 알아내는 것을 막습니다)
    private final String dummyHash;

    UserAuthenticationService(LoadUserPort loadUserPort, SaveUserPort saveUserPort, PasswordHasher passwordHasher) {
        this.loadUserPort = loadUserPort;
        this.saveUserPort = saveUserPort;
        this.passwordHasher = passwordHasher;
        this.dummyHash = passwordHasher.hash("dummy-password-for-timing");
    }

    @Override
    @Transactional
    public Optional<AuthenticatedUser> authenticate(String username, String rawPassword) {
        Optional<User> found = loadUserPort.findByUsername(username);
        String hash = found.map(User::getPasswordHash).orElse(dummyHash);
        boolean passwordMatches = passwordHasher.matches(rawPassword, hash);

        // 실패 이유는 서버 로그에만 남깁니다. (클라이언트에는 항상 같은 메시지)
        if (found.isEmpty()) {
            log.warn("로그인 실패 - 없는 아이디: {}", username);
            return Optional.empty();
        }
        User user = found.get();
        // IdP 로 들어온 사람은 비밀번호가 없어서 위에서 가짜 해시와 견줬습니다. 맞더라도 들여보내면 안 됩니다.
        if (user.getPasswordHash() == null) {
            log.warn("로그인 실패 - IdP 로만 로그인하는 계정: {}", username);
            return Optional.empty();
        }
        if (!passwordMatches) {
            log.warn("로그인 실패 - 비밀번호 틀림: {}", username);
            return Optional.empty();
        }
        if (!user.canLogIn()) {
            log.warn("로그인 실패 - 비활성 계정: {}", username);
            return Optional.empty();
        }

        saveUserPort.saveLastLogin(user.getId(), Instant.now());
        log.info("로그인 성공: {} ({})", user.getUsername(), user.getDisplayName());
        return Optional.of(new AuthenticatedUser(user.getId(), user.getUsername(), user.getDisplayName(),
                user.isAdmin(), user.getLoginVersion()));
    }
}
