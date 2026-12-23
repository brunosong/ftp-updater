package com.ftpupdater.admin.permission.application;

import com.ftpupdater.admin.common.request.Operator;
import com.ftpupdater.admin.permission.application.port.out.PermissionChangePort;
import com.ftpupdater.admin.permission.domain.FolderPermission;
import com.ftpupdater.admin.permission.domain.PermissionChange;
import com.ftpupdater.admin.permission.domain.PermissionChangeAction;
import com.ftpupdater.admin.permission.domain.PermissionGroup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * 그룹·권한 변경 기록을 남깁니다. "누가"는 토큰에서 꺼낸 값(Operator), "언제"는 서버 시각입니다.
 * 기록의 칸이 많아서, 무엇을 바꿨는지에 따라 필요한 것만 받는 메서드로 나눴습니다. 바꾸는 일과 같은 트랜잭션에서 부릅니다.
 */
@Component
class PermissionChangeRecorder {

    private static final Logger log = LoggerFactory.getLogger(PermissionChangeRecorder.class);

    private final PermissionChangePort changePort;

    PermissionChangeRecorder(PermissionChangePort changePort) {
        this.changePort = changePort;
    }

    /** 그룹을 만들거나 지움 */
    void groupChanged(Operator operator, PermissionChangeAction action, PermissionGroup group) {
        save(operator, action, group, null, null, null, null, null, null, null, null);
    }

    void groupRenamed(Operator operator, PermissionGroup before, String newName) {
        save(operator, PermissionChangeAction.RENAME_GROUP, before, null, null, null, null, null, null, null, newName);
    }

    /** 그룹에 사람을 넣거나 뺌 */
    void memberChanged(Operator operator, PermissionChangeAction action, PermissionGroup group, String username) {
        save(operator, action, group, null, username, null, null, null, null, null, null);
    }

    /** 그룹에 권한을 주거나 뺌 */
    void grantChanged(Operator operator, PermissionChangeAction action, PermissionGroup group, FolderPermission permission) {
        save(operator, action, group, permission, null, null, null, null, null, null, null);
    }

    /** 권한을 만들거나 지움 */
    void permissionChanged(Operator operator, PermissionChangeAction action, FolderPermission permission) {
        save(operator, action, null, permission, null, null, null, null, null, null, null);
    }

    void permissionRenamed(Operator operator, FolderPermission before, String newName) {
        save(operator, PermissionChangeAction.RENAME_PERMISSION, null, before, null, null, null, null, null, null, newName);
    }

    void uploadModesChanged(Operator operator, FolderPermission permission, boolean allowNormal, boolean allowTranscoding) {
        save(operator, PermissionChangeAction.CHANGE_UPLOAD_MODE, null, permission, null, null, null, null,
                allowNormal, allowTranscoding, null);
    }

    /** 권한에 폴더를 넣거나 바꿈 */
    void folderSaved(Operator operator, PermissionChangeAction action, FolderPermission permission, String folderPath,
                     boolean canUpload, boolean canChange) {
        save(operator, action, null, permission, null, folderPath, canUpload, canChange, null, null, null);
    }

    void folderRemoved(Operator operator, FolderPermission permission, String folderPath) {
        save(operator, PermissionChangeAction.DISALLOW_FOLDER, null, permission, null, folderPath, null, null, null, null, null);
    }

    private void save(Operator operator, PermissionChangeAction action, PermissionGroup group, FolderPermission permission,
                      String targetUsername, String folderPath, Boolean canUpload, Boolean canChange,
                      Boolean allowNormal, Boolean allowTranscoding, String newName) {
        Long groupId = group == null ? null : group.id();
        String groupName = group == null ? null : group.name();
        Long permissionId = permission == null ? null : permission.id();
        String permissionName = permission == null ? null : permission.name();

        changePort.save(new PermissionChange(null, Instant.now(), operator.username(), operator.displayName(), operator.clientIp(),
                action, groupId, groupName, permissionId, permissionName, targetUsername, folderPath, canUpload, canChange,
                allowNormal, allowTranscoding, newName));
        log.info("권한 변경: {} 이(가) {} (그룹 {}, 권한 {}, 사람 {}, 폴더 {})", operator.username(), action,
                groupName, permissionName, targetUsername, folderPath);
    }
}
