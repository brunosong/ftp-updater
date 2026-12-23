package com.ftpupdater.api.user.application;

import com.ftpupdater.api.user.LoginCheck;
import com.ftpupdater.api.user.application.port.out.LoadUserPort;
import com.ftpupdater.api.user.domain.User;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * [유스케이스] 받은 토큰을 지금도 써도 되는지 확인. 공개 입력 포트(LoginCheck)를 구현합니다.
 * 요청마다 DB 를 한 번 읽지만, 아이디의 UNIQUE 인덱스로 한 줄만 찾아서 가볍습니다.
 * 결과를 잠깐 기억해 두면(캐시) 그동안 비활성 계정이 들어올 수 있어서 기억하지 않습니다.
 */
@Service
class LoginCheckService implements LoginCheck {

    private final LoadUserPort loadUserPort;

    LoginCheckService(LoadUserPort loadUserPort) {
        this.loadUserPort = loadUserPort;
    }

    @Override
    public boolean isStillValid(String username, int loginVersion) {
        Optional<User> found = loadUserPort.findByUsername(username);
        if (found.isEmpty()) {
            return false;
        }
        User user = found.get();
        return user.canLogIn() && user.getLoginVersion() == loginVersion;
    }
}
