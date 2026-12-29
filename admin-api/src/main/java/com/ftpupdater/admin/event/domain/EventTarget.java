package com.ftpupdater.admin.event.domain;

import java.time.Instant;

/**
 * [도메인] 이벤트를 보낼 곳 하나.
 *
 * @param enabled   켜 두었는지. 꺼도 이벤트는 쌓이고, 켜면 이어서 보냅니다.
 * @param updatedAt 마지막으로 바꾼 시각. 두 관리자가 동시에 고칠 때 앞사람 것을 덮어쓰지 않게 견줍니다.
 */
public record EventTarget(long id, boolean enabled, EventTargetSettings settings, Instant createdAt, Instant updatedAt) {
}
