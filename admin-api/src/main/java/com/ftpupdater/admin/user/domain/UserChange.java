package com.ftpupdater.admin.user.domain;

import java.time.Instant;

/**
 * [도메인] 계정 변경 기록 한 줄: 누가 · 언제 · 어디서 · 누구의 계정을 · 어떻게.
 * 남기기만 하고 고치거나 지우지 않습니다. 비밀번호는 담지 않습니다.
 *
 * @param id 저장 전이면 null
 */
public record UserChange(Long id, Instant changedAt, String changedByUsername, String changedByName, String clientIp,
                         UserChangeAction action, Long targetUserId, String targetUsername, String targetName) {
}
