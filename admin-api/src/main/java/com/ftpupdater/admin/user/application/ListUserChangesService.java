package com.ftpupdater.admin.user.application;

import com.ftpupdater.admin.user.application.port.in.ListUserChangesUseCase;
import com.ftpupdater.admin.user.application.port.out.UserChangePort;
import com.ftpupdater.admin.user.domain.UserChange;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * [유스케이스 구현] 한 사람의 계정 변경 기록 보기. "이 번호보다 앞의 것" 으로 나눠서 가져옵니다. (키셋 페이징)
 */
@Service
class ListUserChangesService implements ListUserChangesUseCase {

    private final UserChangePort userChangePort;

    ListUserChangesService(UserChangePort userChangePort) {
        this.userChangePort = userChangePort;
    }

    @Override
    public List<UserChange> listChanges(long userId, Long beforeId, int size) {
        if (beforeId == null) {
            return userChangePort.findLatest(userId, size);
        }
        return userChangePort.findBefore(userId, beforeId, size);
    }
}
