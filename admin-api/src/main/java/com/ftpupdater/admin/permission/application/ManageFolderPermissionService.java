package com.ftpupdater.admin.permission.application;

import com.ftpupdater.admin.common.request.Operator;
import com.ftpupdater.admin.permission.application.port.in.ManageFolderPermissionUseCase;
import com.ftpupdater.admin.permission.application.port.in.PermissionConflictException;
import com.ftpupdater.admin.permission.application.port.in.PermissionNotFoundException;
import com.ftpupdater.admin.permission.application.port.out.FolderPermissionPort;
import com.ftpupdater.admin.permission.application.port.out.PermissionGroupPort;
import com.ftpupdater.admin.permission.domain.FolderPermission;
import com.ftpupdater.admin.permission.domain.PermissionChangeAction;
import com.ftpupdater.admin.permission.domain.PermissionFolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * [유스케이스 구현] 폴더 권한, 권한에 든 폴더, 접속 바꾸기.
 * 모두 같은 순서입니다: 권한을 잠금 → 바꿈 → 정말 바뀌었으면 변경 기록. 한 트랜잭션이라 둘 다 되거나 둘 다 안 됩니다.
 */
@Service
class ManageFolderPermissionService implements ManageFolderPermissionUseCase {

    private final FolderPermissionPort permissionPort;
    private final PermissionGroupPort groupPort;
    private final PermissionChangeRecorder recorder;

    ManageFolderPermissionService(FolderPermissionPort permissionPort, PermissionGroupPort groupPort,
                                  PermissionChangeRecorder recorder) {
        this.permissionPort = permissionPort;
        this.groupPort = groupPort;
        this.recorder = recorder;
    }

    // ───────── 권한 ─────────

    @Override
    @Transactional
    public FolderPermission createPermission(Operator operator, String name) {
        FolderPermission permission = permissionPort.insertPermission(name, Instant.now())
                .orElseThrow(() -> new PermissionConflictException("이미 있는 권한 이름입니다: " + name));
        recorder.permissionChanged(operator, PermissionChangeAction.CREATE_PERMISSION, permission);
        return permission;
    }

    @Override
    @Transactional
    public FolderPermission renamePermission(Operator operator, long permissionId, String newName) {
        FolderPermission permission = lockPermission(permissionId);
        if (permission.name().equals(newName)) {
            return permission; // 이미 그대로임
        }
        if (!permissionPort.renamePermission(permissionId, newName)) {
            throw new PermissionConflictException("이미 있는 권한 이름입니다: " + newName);
        }
        recorder.permissionRenamed(operator, permission, newName);
        return new FolderPermission(permission.id(), newName, permission.createdAt(),
                permission.allowNormal(), permission.allowTranscoding());
    }

    @Override
    @Transactional
    public void deletePermission(Operator operator, long permissionId) {
        FolderPermission permission = lockPermission(permissionId);
        if (groupPort.hasGroupsWith(permissionId)) {
            throw new PermissionConflictException("이 권한을 가진 그룹이 있습니다. 먼저 그룹에서 빼 주세요: " + permission.name());
        }
        permissionPort.deletePermission(permissionId);
        recorder.permissionChanged(operator, PermissionChangeAction.DELETE_PERMISSION, permission);
    }

    @Override
    @Transactional
    public FolderPermission changeUploadModes(Operator operator, long permissionId, boolean allowNormal, boolean allowTranscoding) {
        FolderPermission permission = lockPermission(permissionId);
        if (permission.allowNormal() == allowNormal && permission.allowTranscoding() == allowTranscoding) {
            return permission; // 이미 그대로임
        }
        permissionPort.saveUploadModes(permissionId, allowNormal, allowTranscoding);
        recorder.uploadModesChanged(operator, permission, allowNormal, allowTranscoding);
        return new FolderPermission(permission.id(), permission.name(), permission.createdAt(), allowNormal, allowTranscoding);
    }

    // ───────── 권한에 든 폴더 ─────────

    @Override
    @Transactional
    public void allowFolder(Operator operator, long permissionId, String folderPath, boolean canUpload, boolean canChange) {
        FolderPermission permission = lockPermission(permissionId);

        PermissionChangeAction action = PermissionChangeAction.ALLOW_FOLDER;
        Optional<PermissionFolder> before = permissionPort.findFolder(permissionId, folderPath);
        if (before.isPresent()) {
            if (before.get().canUpload() == canUpload && before.get().canChange() == canChange) {
                return; // 이미 그대로임
            }
            action = PermissionChangeAction.CHANGE_FOLDER;
        }

        permissionPort.saveFolder(permissionId, folderPath, canUpload, canChange);
        recorder.folderSaved(operator, action, permission, folderPath, canUpload, canChange);
    }

    @Override
    @Transactional
    public void disallowFolder(Operator operator, long permissionId, String folderPath) {
        FolderPermission permission = lockPermission(permissionId);
        if (permissionPort.deleteFolder(permissionId, folderPath)) {
            recorder.folderRemoved(operator, permission, folderPath);
        }
    }

    // ───────── 도우미 ─────────

    private FolderPermission lockPermission(long permissionId) {
        return permissionPort.lockPermission(permissionId)
                .orElseThrow(() -> new PermissionNotFoundException("폴더 권한을 찾을 수 없습니다. (번호 " + permissionId + ")"));
    }
}
