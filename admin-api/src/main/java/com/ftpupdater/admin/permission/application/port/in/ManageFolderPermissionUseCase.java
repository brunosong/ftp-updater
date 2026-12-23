package com.ftpupdater.admin.permission.application.port.in;

import com.ftpupdater.admin.common.request.Operator;
import com.ftpupdater.admin.permission.domain.FolderPermission;

/**
 * [입력 포트] 폴더 권한 바꾸기: 권한, 권한에 든 폴더, 올릴 때 쓸 수 있는 접속.
 * 바꾸면 이 권한을 가진 모든 그룹의 다음 파일 요청부터 적용됩니다.
 * 모두 변경 기록을 같은 트랜잭션에서 남깁니다. 이미 그 상태라 바뀐 것이 없으면 기록하지 않습니다.
 * 없는 권한이면 PermissionNotFoundException
 */
public interface ManageFolderPermissionUseCase {

    /** 새 권한은 폴더가 없고 일반 접속만 됩니다. 같은 이름이 있으면 PermissionConflictException */
    FolderPermission createPermission(Operator operator, String name);

    /** 같은 이름이 있으면 PermissionConflictException. 바뀐 권한을 돌려줍니다. */
    FolderPermission renamePermission(Operator operator, long permissionId, String newName);

    /** 이 권한을 가진 그룹이 있으면 PermissionConflictException (여러 명이 한꺼번에 막히는 실수를 막음) */
    void deletePermission(Operator operator, long permissionId);

    /** 이 권한의 폴더에 올릴 때 쓸 수 있는 접속을 정합니다. 바뀐 권한을 돌려줍니다. */
    FolderPermission changeUploadModes(Operator operator, long permissionId, boolean allowNormal, boolean allowTranscoding);

    /** 권한에 폴더를 넣습니다. 이미 있는 폴더면 할 수 있는 일을 새 값으로 바꿉니다. */
    void allowFolder(Operator operator, long permissionId, String folderPath, boolean canUpload, boolean canChange);

    void disallowFolder(Operator operator, long permissionId, String folderPath);
}
