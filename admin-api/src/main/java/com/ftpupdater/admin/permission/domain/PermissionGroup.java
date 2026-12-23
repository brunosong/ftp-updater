package com.ftpupdater.admin.permission.domain;

import java.time.Instant;

/** [도메인] 그룹. 사람과 허용 폴더를 묶습니다. */
public record PermissionGroup(long id, String name, Instant createdAt) {
}
