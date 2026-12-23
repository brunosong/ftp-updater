package com.ftpupdater.admin.permission.domain;

/** [도메인] 그룹에 속한 사람 */
public record GroupMember(String username, String displayName, boolean enabled) {
}
