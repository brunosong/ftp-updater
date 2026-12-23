package com.ftpupdater.admin.permission.domain;

import java.time.Instant;

/** [도메인] 사용자 그룹. 사람을 묶은 것이고, 폴더 권한(FolderPermission)을 골라서 가집니다. */
public record PermissionGroup(long id, String name, Instant createdAt) {
}
