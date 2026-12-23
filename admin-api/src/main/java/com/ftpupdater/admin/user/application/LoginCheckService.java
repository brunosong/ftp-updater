package com.ftpupdater.admin.user.application;

import com.ftpupdater.admin.user.LoginCheck;
import com.ftpupdater.admin.user.application.port.out.LoadUserAccountPort;
import com.ftpupdater.admin.user.domain.UserAccount;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * [유스케이스 구현] 받은 토큰을 지금도 써도 되는지 확인. (공개 입력 포트 LoginCheck)
 * 요청마다 DB 를 한 번 읽습니다. 결과를 기억해 두면 그동안 비활성 계정이 들어올 수 있어서 기억하지 않습니다.
 */
@Service
class LoginCheckService implements LoginCheck {

    private final LoadUserAccountPort loadUserAccountPort;

    LoginCheckService(LoadUserAccountPort loadUserAccountPort) {
        this.loadUserAccountPort = loadUserAccountPort;
    }

    @Override
    public boolean isStillValid(String username, int loginVersion) {
        Optional<UserAccount> found = loadUserAccountPort.findByUsername(username);
        if (found.isEmpty()) {
            return false;
        }
        UserAccount user = found.get();
        return user.enabled() && user.loginVersion() == loginVersion;
    }
}
