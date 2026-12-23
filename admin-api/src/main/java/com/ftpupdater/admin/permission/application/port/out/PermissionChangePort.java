package com.ftpupdater.admin.permission.application.port.out;

import com.ftpupdater.admin.permission.domain.PermissionChange;
import com.ftpupdater.admin.permission.domain.PermissionChangeKind;

import java.util.List;

/**
 * [출력 포트] 권한 변경 기록 남기기와 읽기. 고치기·지우기는 일부러 없습니다.
 */
public interface PermissionChangePort {

    void save(PermissionChange change);

    /** 최근 것부터. kind, groupId, permissionId, beforeId 는 null 이면 조건 없음 */
    List<PermissionChange> find(PermissionChangeKind kind, Long groupId, Long permissionId, Long beforeId, int size);
}
