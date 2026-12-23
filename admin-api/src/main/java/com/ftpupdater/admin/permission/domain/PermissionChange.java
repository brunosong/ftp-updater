package com.ftpupdater.admin.permission.domain;

import java.time.Instant;

/**
 * [도메인] 권한 변경 기록 한 줄: 누가 · 언제 · 어디서 · 어느 그룹을 · 어떻게.
 * 남기기만 하고 고치거나 지우지 않습니다.
 *
 * @param id             저장 전이면 null
 * @param targetUsername 사람을 넣고 뺄 때만
 * @param folderPath     폴더를 허용하고 뺄 때만
 * @param canUpload      폴더를 허용하거나 바꿀 때 그 뒤의 값
 * @param canChange      폴더를 허용하거나 바꿀 때 그 뒤의 값
 * @param allowNormal    접속을 바꿀 때만 그 뒤의 값
 * @param allowTranscoding 접속을 바꿀 때만 그 뒤의 값
 * @param newGroupName   그룹 이름을 바꿀 때만 바꾼 뒤 이름 (groupName 은 바꾸기 전 이름)
 */
public record PermissionChange(Long id, Instant changedAt, String changedByUsername, String changedByName,
                               String clientIp, PermissionChangeAction action, long groupId, String groupName,
                               String targetUsername, String folderPath, Boolean canUpload, Boolean canChange,
                               Boolean allowNormal, Boolean allowTranscoding, String newGroupName) {
}
