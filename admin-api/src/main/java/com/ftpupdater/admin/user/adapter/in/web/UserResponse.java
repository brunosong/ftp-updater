package com.ftpupdater.admin.user.adapter.in.web;

import com.ftpupdater.admin.user.domain.UserAccount;

import java.time.Instant;

/**
 * 사용자 목록 응답의 한 줄. 시각은 UTC 입니다. (화면에서 보는 사람의 시간대로 바꿈)
 */
record UserResponse(Long id, String username, String displayName, boolean enabled, boolean admin,
                    Instant createdAt, Instant lastLoginAt) {

    static UserResponse from(UserAccount user) {
        return new UserResponse(user.id(), user.username(), user.displayName(), user.enabled(), user.admin(),
                user.createdAt(), user.lastLoginAt());
    }
}
