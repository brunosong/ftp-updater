package com.ftpupdater.admin.permission.application.port.in;

import com.ftpupdater.admin.common.request.Operator;
import com.ftpupdater.admin.permission.domain.PermissionGroup;

/**
 * [입력 포트] 사용자 그룹 바꾸기: 그룹, 그룹의 사람, 그룹이 가진 폴더 권한. 바꾼 순간부터 다음 파일 요청에 적용됩니다.
 * 모두 변경 기록을 같은 트랜잭션에서 남깁니다. 이미 그 상태라 바뀐 것이 없으면 기록하지 않습니다.
 * 없는 그룹이면 PermissionNotFoundException
 */
public interface ManageGroupUseCase {

    /** 같은 이름이 있으면 PermissionConflictException */
    PermissionGroup createGroup(Operator operator, String name);

    /** 이름만 바뀌고 사람과 권한은 그대로입니다. 같은 이름이 있으면 PermissionConflictException. 바뀐 그룹을 돌려줍니다. */
    PermissionGroup renameGroup(Operator operator, long groupId, String newName);

    /** 사람이 남아 있으면 PermissionConflictException (여러 명이 한꺼번에 막히는 실수를 막음) */
    void deleteGroup(Operator operator, long groupId);

    /** 없는 아이디면 PermissionNotFoundException */
    void addMember(Operator operator, long groupId, String username);

    void removeMember(Operator operator, long groupId, String username);

    /** 그룹에 폴더 권한을 줍니다. 없는 권한이면 PermissionNotFoundException */
    void grantPermission(Operator operator, long groupId, long permissionId);

    void revokePermission(Operator operator, long groupId, long permissionId);
}
