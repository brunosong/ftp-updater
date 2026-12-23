package com.ftpupdater.admin.user.adapter.in.web;

import com.ftpupdater.admin.user.domain.UserChange;

import java.time.Instant;

/**
 * 계정 변경 기록 응답의 한 줄. 시각은 UTC 입니다.
 */
record UserChangeResponse(Long id, Instant changedAt, String changedByUsername, String changedByName,
                          String clientIp, String action) {

    static UserChangeResponse from(UserChange change) {
        return new UserChangeResponse(change.id(), change.changedAt(), change.changedByUsername(),
                change.changedByName(), change.clientIp(), change.action().name());
    }
}
