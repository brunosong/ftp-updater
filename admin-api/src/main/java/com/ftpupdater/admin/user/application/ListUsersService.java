package com.ftpupdater.admin.user.application;

import com.ftpupdater.admin.user.application.port.in.ListUsersUseCase;
import com.ftpupdater.admin.user.application.port.out.LoadUserAccountPort;
import com.ftpupdater.admin.user.domain.UserAccount;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * [유스케이스 구현] 사용자 목록 보기.
 * 사용자가 많아도 느려지지 않게 "이 아이디 다음부터" 로 나눠서 가져옵니다. (키셋 페이징)
 */
@Service
class ListUsersService implements ListUsersUseCase {

    private final LoadUserAccountPort loadUserAccountPort;

    ListUsersService(LoadUserAccountPort loadUserAccountPort) {
        this.loadUserAccountPort = loadUserAccountPort;
    }

    @Override
    public List<UserAccount> listUsers(String fromUsername, String afterUsername, int size) {
        if (afterUsername != null) {
            return loadUserAccountPort.findNextPage(afterUsername, size);
        }
        if (fromUsername != null) {
            return loadUserAccountPort.findPageFrom(fromUsername, size);
        }
        return loadUserAccountPort.findFirstPage(size);
    }
}
