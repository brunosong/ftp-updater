package com.ftpupdater.admin.permission.application;

import com.ftpupdater.admin.common.request.Operator;
import com.ftpupdater.admin.permission.application.port.in.ManageGroupUseCase;
import com.ftpupdater.admin.permission.application.port.in.PermissionConflictException;
import com.ftpupdater.admin.permission.application.port.in.PermissionNotFoundException;
import com.ftpupdater.admin.permission.application.port.out.FolderPermissionPort;
import com.ftpupdater.admin.permission.application.port.out.PermissionGroupPort;
import com.ftpupdater.admin.permission.domain.FolderPermission;
import com.ftpupdater.admin.permission.domain.PermissionChangeAction;
import com.ftpupdater.admin.permission.domain.PermissionGroup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * [유스케이스 구현] 그룹, 그룹의 사람, 그룹이 가진 권한 바꾸기.
 * 모두 같은 순서입니다: 그룹을 잠금 → 바꿈 → 정말 바뀌었으면 변경 기록. 한 트랜잭션이라 둘 다 되거나 둘 다 안 됩니다.
 */
@Service
class ManageGroupService implements ManageGroupUseCase {

    private final PermissionGroupPort groupPort;
    private final FolderPermissionPort permissionPort;
    private final PermissionChangeRecorder recorder;

    ManageGroupService(PermissionGroupPort groupPort, FolderPermissionPort permissionPort, PermissionChangeRecorder recorder) {
        this.groupPort = groupPort;
        this.permissionPort = permissionPort;
        this.recorder = recorder;
    }

    // ───────── 그룹 ─────────

    @Override
    @Transactional
    public PermissionGroup createGroup(Operator operator, String name) {
        PermissionGroup group = groupPort.insertGroup(name, Instant.now())
                .orElseThrow(() -> new PermissionConflictException("이미 있는 그룹 이름입니다: " + name));
        recorder.groupChanged(operator, PermissionChangeAction.CREATE_GROUP, group);
        return group;
    }

    @Override
    @Transactional
    public PermissionGroup renameGroup(Operator operator, long groupId, String newName) {
        PermissionGroup group = lockGroup(groupId);
        if (group.name().equals(newName)) {
            return group; // 이미 그대로임
        }
        if (!groupPort.renameGroup(groupId, newName)) {
            throw new PermissionConflictException("이미 있는 그룹 이름입니다: " + newName);
        }
        recorder.groupRenamed(operator, group, newName);
        return new PermissionGroup(group.id(), newName, group.createdAt());
    }

    @Override
    @Transactional
    public void deleteGroup(Operator operator, long groupId) {
        PermissionGroup group = lockGroup(groupId);
        if (groupPort.hasMembers(groupId)) {
            throw new PermissionConflictException("그룹에 사람이 남아 있습니다. 먼저 모두 빼 주세요: " + group.name());
        }
        groupPort.deleteGroup(groupId);
        recorder.groupChanged(operator, PermissionChangeAction.DELETE_GROUP, group);
    }

    // ───────── 사람 ─────────

    @Override
    @Transactional
    public void addMember(Operator operator, long groupId, String username) {
        PermissionGroup group = lockGroup(groupId);
        if (!groupPort.userExists(username)) {
            throw new PermissionNotFoundException("없는 아이디입니다: " + username);
        }
        if (groupPort.insertMember(groupId, username)) {
            recorder.memberChanged(operator, PermissionChangeAction.ADD_MEMBER, group, username);
        }
    }

    @Override
    @Transactional
    public void removeMember(Operator operator, long groupId, String username) {
        PermissionGroup group = lockGroup(groupId);
        if (groupPort.deleteMember(groupId, username)) {
            recorder.memberChanged(operator, PermissionChangeAction.REMOVE_MEMBER, group, username);
        }
    }

    // ───────── 그룹이 가진 권한 ─────────

    @Override
    @Transactional
    public void grantPermission(Operator operator, long groupId, long permissionId) {
        PermissionGroup group = lockGroup(groupId);
        FolderPermission permission = lockPermission(permissionId);
        if (groupPort.insertGrant(groupId, permissionId)) {
            recorder.grantChanged(operator, PermissionChangeAction.GRANT_PERMISSION, group, permission);
        }
    }

    @Override
    @Transactional
    public void revokePermission(Operator operator, long groupId, long permissionId) {
        PermissionGroup group = lockGroup(groupId);
        FolderPermission permission = lockPermission(permissionId);
        if (groupPort.deleteGrant(groupId, permissionId)) {
            recorder.grantChanged(operator, PermissionChangeAction.REVOKE_PERMISSION, group, permission);
        }
    }

    // ───────── 도우미 ─────────

    private PermissionGroup lockGroup(long groupId) {
        return groupPort.lockGroup(groupId)
                .orElseThrow(() -> new PermissionNotFoundException("그룹을 찾을 수 없습니다. (번호 " + groupId + ")"));
    }

    /** 권한도 잠급니다. 주는 사이에 다른 관리자가 그 권한을 지우거나 이름을 바꾸지 못하게. (언제나 그룹 먼저, 권한 나중) */
    private FolderPermission lockPermission(long permissionId) {
        return permissionPort.lockPermission(permissionId)
                .orElseThrow(() -> new PermissionNotFoundException("폴더 권한을 찾을 수 없습니다. (번호 " + permissionId + ")"));
    }
}
