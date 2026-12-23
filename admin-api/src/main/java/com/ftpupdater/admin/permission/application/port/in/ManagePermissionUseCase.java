package com.ftpupdater.admin.permission.application.port.in;

import com.ftpupdater.admin.common.request.Operator;
import com.ftpupdater.admin.permission.domain.PermissionGroup;

/**
 * [입력 포트] 그룹·사람·폴더 바꾸기. 바꾼 순간부터 다음 파일 요청에 적용됩니다.
 * 모두 변경 기록을 같은 트랜잭션에서 남깁니다. 이미 그 상태라 바뀐 것이 없으면 기록하지 않습니다.
 * 없는 그룹이면 PermissionNotFoundException
 */
public interface ManagePermissionUseCase {

    /** 새 그룹은 일반 접속만 됩니다. 같은 이름이 있으면 PermissionConflictException */
    PermissionGroup createGroup(Operator operator, String name);

    /** 이름만 바뀌고 사람과 폴더 권한은 그대로입니다. 같은 이름이 있으면 PermissionConflictException. 바뀐 그룹을 돌려줍니다. */
    PermissionGroup renameGroup(Operator operator, long groupId, String newName);

    /** 사람이 남아 있으면 PermissionConflictException (여러 명이 한꺼번에 막히는 실수를 막음) */
    void deleteGroup(Operator operator, long groupId);

    /** 이 그룹의 폴더에 올릴 때 쓸 수 있는 접속을 정합니다. 바뀐 그룹을 돌려줍니다. */
    PermissionGroup changeUploadModes(Operator operator, long groupId, boolean allowNormal, boolean allowTranscoding);

    /** 없는 아이디면 PermissionNotFoundException */
    void addMember(Operator operator, long groupId, String username);

    void removeMember(Operator operator, long groupId, String username);

    /** 폴더를 허용합니다. 이미 허용한 폴더면 할 수 있는 일을 새 값으로 바꿉니다. */
    void allowFolder(Operator operator, long groupId, String folderPath, boolean canUpload, boolean canChange);

    void disallowFolder(Operator operator, long groupId, String folderPath);
}
