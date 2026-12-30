package com.ftpupdater.api.user.application;

import com.ftpupdater.api.user.AuthenticatedUser;
import com.ftpupdater.api.user.IdpUser;
import com.ftpupdater.api.user.IdpUserLogin;
import com.ftpupdater.api.user.IdpUserRejectedException;
import com.ftpupdater.api.user.application.port.out.IdpUserPort;
import com.ftpupdater.api.user.domain.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

/**
 * [유스케이스] IdP 가 확인해 준 사람을 우리 쪽 사용자로 바꾸기. 공개 입력 포트(IdpUserLogin)를 구현합니다.
 *   1) IdP 고유번호로 찾고, 없으면 새로 등록합니다. 아이디는 이때의 이메일로 정하고 그 뒤로 바꾸지 않습니다.
 *      (그룹과 기록이 아이디로 사람을 가리키기 때문)
 *   2) 비활성 계정이면 거절합니다.
 *   3) 이름과 마지막 로그인 시각을 남깁니다.
 */
@Service
class IdpUserLoginService implements IdpUserLogin {

    private static final Logger log = LoggerFactory.getLogger(IdpUserLoginService.class);

    /** app_user 의 username, display_name 칸 길이 */
    private static final int MAX_LENGTH = 50;

    private final IdpUserPort idpUserPort;
    private final String initialAdminSubject;

    IdpUserLoginService(IdpUserPort idpUserPort,
                        @Value("${app.init-admin.idp-subject}") String initialAdminSubject) {
        this.idpUserPort = idpUserPort;
        this.initialAdminSubject = initialAdminSubject;
    }

    @Override
    @Transactional
    public AuthenticatedUser logIn(IdpUser idpUser) {
        Optional<User> found = idpUserPort.findByIdpUser(idpUser);
        User user = found.isPresent() ? found.get() : register(idpUser);

        if (!user.canLogIn()) {
            log.warn("IdP 로그인 거절 - 비활성 계정: {}", user.getUsername());
            throw new IdpUserRejectedException("사용할 수 없는 계정입니다. 관리자에게 문의하세요.");
        }

        String displayName = displayNameOf(idpUser, user.getUsername());
        idpUserPort.saveLogin(user.getId(), displayName, Instant.now());
        log.info("IdP 로그인 성공: {} ({})", user.getUsername(), displayName);
        return new AuthenticatedUser(user.getId(), user.getUsername(), displayName,
                user.isAdmin(), user.getLoginVersion());
    }

    private User register(IdpUser idpUser) {
        String username = usernameOf(idpUser);
        boolean admin = idpUser.subject().equals(initialAdminSubject);
        idpUserPort.insertIfAbsent(idpUser, username, displayNameOf(idpUser, username), admin, Instant.now());

        // 등록했는데도 없으면, 같은 이메일을 다른 사람이 아이디로 쓰고 있는 것입니다.
        // 그 계정으로 들여보내면 두 사람의 권한과 기록이 섞이므로 거절합니다.
        Optional<User> registered = idpUserPort.findByIdpUser(idpUser);
        if (registered.isEmpty()) {
            log.warn("IdP 로그인 거절 - 다른 사람이 쓰는 아이디: {} (IdP 고유번호 {})", username, idpUser.subject());
            throw new IdpUserRejectedException("같은 이메일을 쓰는 다른 계정이 있습니다. 관리자에게 문의하세요.");
        }
        log.info("IdP 로 처음 온 사용자를 등록함: {} (관리자: {})", username, admin);
        return registered.get();
    }

    private static String usernameOf(IdpUser idpUser) {
        String email = idpUser.email();
        if (email == null || email.isBlank()) {
            throw new IdpUserRejectedException("로그인 서버에 이메일이 등록되어 있지 않습니다. 관리자에게 문의하세요.");
        }
        if (email.length() > MAX_LENGTH) {
            throw new IdpUserRejectedException("이메일이 " + MAX_LENGTH + "자를 넘어 쓸 수 없습니다. 관리자에게 문의하세요.");
        }
        return email.toLowerCase(Locale.ROOT);
    }

    /** IdP 의 이름. 없으면 아이디를 보여주고, 칸보다 길면 자릅니다. */
    private static String displayNameOf(IdpUser idpUser, String username) {
        String name = idpUser.name();
        if (name == null || name.isBlank()) {
            return username;
        }
        if (name.length() > MAX_LENGTH) {
            return name.substring(0, MAX_LENGTH);
        }
        return name;
    }
}
