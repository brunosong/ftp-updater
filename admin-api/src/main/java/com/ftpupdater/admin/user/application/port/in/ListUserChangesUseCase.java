package com.ftpupdater.admin.user.application.port.in;

import com.ftpupdater.admin.user.domain.UserChange;

import java.util.List;

/**
 * [입력 포트] 한 사람의 계정 변경 기록 보기.
 */
public interface ListUserChangesUseCase {

    /**
     * 최근 것부터 한 쪽을 돌려줍니다.
     *
     * @param beforeId 이 번호보다 앞의 것부터. 첫 쪽이면 null
     */
    List<UserChange> listChanges(long userId, Long beforeId, int size);
}
