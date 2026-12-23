package com.ftpupdater.admin.user.application;

import com.ftpupdater.admin.common.request.Operator;
import com.ftpupdater.admin.user.application.port.in.CannotDisableSelfException;
import com.ftpupdater.admin.user.application.port.in.CannotRevokeSelfException;
import com.ftpupdater.admin.user.application.port.in.ManageUserUseCase;
import com.ftpupdater.admin.user.application.port.in.PasswordIssued;
import com.ftpupdater.admin.user.application.port.in.UserNotFoundException;
import com.ftpupdater.admin.user.application.port.in.UsernameTakenException;
import com.ftpupdater.admin.user.application.port.out.LoadUserAccountPort;
import com.ftpupdater.admin.user.application.port.out.PasswordHasher;
import com.ftpupdater.admin.user.application.port.out.SaveUserAccountPort;
import com.ftpupdater.admin.user.application.port.out.UserChangePort;
import com.ftpupdater.admin.user.domain.UserAccount;
import com.ftpupdater.admin.user.domain.UserChange;
import com.ftpupdater.admin.user.domain.UserChangeAction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * [유스케이스 구현] 계정 추가, 비활성화·활성화, 관리자 정하기, 비밀번호 초기화.
 * 계정 변경과 변경 기록은 한 트랜잭션입니다. 둘 다 되거나 둘 다 안 됩니다.
 */
@Service
class ManageUserService implements ManageUserUseCase {

    private static final Logger log = LoggerFactory.getLogger(ManageUserService.class);

    private final LoadUserAccountPort loadUserAccountPort;
    private final SaveUserAccountPort saveUserAccountPort;
    private final UserChangePort userChangePort;
    private final PasswordHasher passwordHasher;

    ManageUserService(LoadUserAccountPort loadUserAccountPort, SaveUserAccountPort saveUserAccountPort,
                      UserChangePort userChangePort, PasswordHasher passwordHasher) {
        this.loadUserAccountPort = loadUserAccountPort;
        this.saveUserAccountPort = saveUserAccountPort;
        this.userChangePort = userChangePort;
        this.passwordHasher = passwordHasher;
    }

    @Override
    @Transactional
    public PasswordIssued create(Operator operator, String username, String displayName, boolean admin) {
        String temporaryPassword = TemporaryPassword.create();
        boolean inserted = saveUserAccountPort.insertIfAbsent(
                username, passwordHasher.hash(temporaryPassword), displayName, admin, Instant.now());
        if (!inserted) {
            throw new UsernameTakenException(username);
        }

        UserAccount created = loadUserAccountPort.findByUsername(username).orElseThrow();
        UserChangeAction action = admin ? UserChangeAction.CREATE_ADMIN : UserChangeAction.CREATE;
        recordChange(operator, action, created);
        return new PasswordIssued(created, temporaryPassword);
    }

    @Override
    @Transactional
    public UserAccount disable(Operator operator, long userId) {
        UserAccount user = findUser(userId);
        if (user.username().equals(operator.username())) {
            throw new CannotDisableSelfException();
        }
        return changeEnabled(operator, user, false, UserChangeAction.DISABLE);
    }

    @Override
    @Transactional
    public UserAccount enable(Operator operator, long userId) {
        return changeEnabled(operator, findUser(userId), true, UserChangeAction.ENABLE);
    }

    @Override
    @Transactional
    public UserAccount changeAdmin(Operator operator, long userId, boolean admin) {
        UserAccount user = findUser(userId);
        if (!admin && user.username().equals(operator.username())) {
            throw new CannotRevokeSelfException();
        }
        boolean changed = saveUserAccountPort.changeAdmin(userId, admin);
        if (changed) {
            UserChangeAction action = admin ? UserChangeAction.GRANT_ADMIN : UserChangeAction.REVOKE_ADMIN;
            recordChange(operator, action, user);
        }
        return findUser(userId);
    }

    @Override
    @Transactional
    public PasswordIssued resetPassword(Operator operator, long userId) {
        UserAccount user = findUser(userId);
        String temporaryPassword = TemporaryPassword.create();
        saveUserAccountPort.changePassword(userId, passwordHasher.hash(temporaryPassword));
        recordChange(operator, UserChangeAction.RESET_PASSWORD, user);
        return new PasswordIssued(user, temporaryPassword);
    }

    /** 이미 그 상태이면(두 번 누름, 다른 관리자가 먼저 함) 바뀐 것이 없으므로 기록도 남기지 않습니다. */
    private UserAccount changeEnabled(Operator operator, UserAccount user, boolean enabled, UserChangeAction action) {
        boolean changed = saveUserAccountPort.changeEnabled(user.id(), enabled);
        if (changed) {
            recordChange(operator, action, user);
        }
        return findUser(user.id());
    }

    private UserAccount findUser(long userId) {
        return loadUserAccountPort.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
    }

    private void recordChange(Operator operator, UserChangeAction action, UserAccount target) {
        userChangePort.save(new UserChange(null, Instant.now(), operator.username(), operator.displayName(),
                operator.clientIp(), action, target.id(), target.username(), target.displayName()));
        log.info("계정 변경: {} 이(가) {} 에게 {}", operator.username(), target.username(), action);
    }
}
