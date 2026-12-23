package com.ftpupdater.admin.permission.domain;

import java.time.Instant;

/**
 * [도메인] 그룹·권한 변경 기록 한 줄: 누가 · 언제 · 어디서 · 무엇을 · 어떻게.
 * 남기기만 하고 고치거나 지우지 않습니다. 해당하지 않는 칸은 null 입니다. (만들기는 PermissionChangeRecorder)
 *
 * @param id               저장 전이면 null
 * @param groupId          그룹을 바꿨거나, 그룹에 권한을 주고 뺐을 때
 * @param permissionId     폴더 권한을 바꿨거나, 그룹에 권한을 주고 뺐을 때. V12 전의 폴더 기록은 그룹에 바로 허용해서 그룹만 있음
 * @param targetUsername   사람을 넣고 뺄 때만
 * @param folderPath       폴더를 넣고 바꾸고 뺄 때만
 * @param canUpload        폴더를 넣거나 바꿀 때 그 뒤의 값
 * @param canChange        폴더를 넣거나 바꿀 때 그 뒤의 값
 * @param allowNormal      접속을 바꿀 때만 그 뒤의 값
 * @param allowTranscoding 접속을 바꿀 때만 그 뒤의 값
 * @param newName          이름을 바꿀 때만 바꾼 뒤 이름 (groupName, permissionName 은 바꾸기 전 이름)
 */
public record PermissionChange(Long id, Instant changedAt, String changedByUsername, String changedByName,
                               String clientIp, PermissionChangeAction action,
                               Long groupId, String groupName, Long permissionId, String permissionName,
                               String targetUsername, String folderPath, Boolean canUpload, Boolean canChange,
                               Boolean allowNormal, Boolean allowTranscoding, String newName) {
}
