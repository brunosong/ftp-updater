package com.ftpupdater.api.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 서버가 처음 켜졌을 때 사용자가 한 명도 없으면 관리자 계정을 하나 만듭니다.
 * 아이디/비밀번호는 application.yml 의 app.init-admin 설정을 따릅니다.
 */
@Component
public class InitialAdminCreator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InitialAdminCreator.class);

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;
    private final String displayName;

    public InitialAdminCreator(AppUserRepository users,
                               PasswordEncoder passwordEncoder,
                               @Value("${app.init-admin.username}") String username,
                               @Value("${app.init-admin.password}") String password,
                               @Value("${app.init-admin.display-name}") String displayName) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
        this.displayName = displayName;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        users.save(new AppUser(username, passwordEncoder.encode(password), displayName));
        log.warn("사용자가 없어서 최초 관리자 계정 '{}'을(를) 만들었습니다. 비밀번호를 꼭 바꾸세요.", username);
    }
}
