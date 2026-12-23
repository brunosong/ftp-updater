package com.ftpupdater.admin.user.application.port.out;

import com.ftpupdater.admin.user.domain.UserChange;

import java.util.List;

/**
 * [출력 포트] 계정 변경 기록 남기기와 읽기. 고치기·지우기는 일부러 없습니다.
 */
public interface UserChangePort {

    void save(UserChange change);

    /** 최근 것부터 size 개 */
    List<UserChange> findLatest(long targetUserId, int size);

    /** beforeId 보다 앞의 것을 최근 것부터 size 개 */
    List<UserChange> findBefore(long targetUserId, long beforeId, int size);
}
