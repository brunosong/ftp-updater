package com.ftpupdater.admin.event.domain;

import java.time.Instant;

/**
 * [도메인] 보낼 곳 변경 기록 한 줄: 누가 · 언제 · 어디서 · 무엇을 · 어떻게. 남기기만 하고 고치거나 지우지 않습니다.
 *
 * @param id     저장 전이면 null
 * @param detail 무엇이 어떻게 바뀌었나. 헤더의 값은 넣지 않습니다. 없으면 null
 */
public record EventTargetChange(Long id, Instant changedAt, String changedByUsername, String changedByName, String clientIp,
                                EventTargetChangeAction action, long targetId, String targetName, String detail) {
}
