package com.ftpupdater.admin.permission.application;

import com.ftpupdater.admin.common.request.Operator;
import com.ftpupdater.admin.permission.application.port.in.ManagePermissionUseCase;
import com.ftpupdater.admin.permission.application.port.in.PermissionConflictException;
import com.ftpupdater.admin.permission.application.port.in.PermissionNotFoundException;
import com.ftpupdater.admin.permission.application.port.out.PermissionChangePort;
import com.ftpupdater.admin.permission.application.port.out.PermissionGroupPort;
import com.ftpupdater.admin.permission.domain.GroupFolder;
import com.ftpupdater.admin.permission.domain.PermissionChange;
import com.ftpupdater.admin.permission.domain.PermissionChangeAction;
import com.ftpupdater.admin.permission.domain.PermissionGroup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * [유스케이스 구현] 그룹·사람·폴더 바꾸기.
 * 모두 같은 순서입니다: 그룹을 잠금 → 바꿈 → 정말 바뀌었으면 변경 기록. 한 트랜잭션이라 둘 다 되거나 둘 다 안 됩니다.
 */
@Service
class ManagePermissionService implements ManagePermissionUseCase {

    private static final Logger log = LoggerFactory.getLogger(ManagePermissionService.class);

    private final PermissionGroupPort groupPort;
    private final PermissionChangePort changePort;

    ManagePermissionService(PermissionGroupPort groupPort, PermissionChangePort changePort) {
        this.groupPort = groupPort;
        this.changePort = changePort;
    }

    // ───────── 그룹 ─────────

    @Override
    @Transactional
    public PermissionGroup createGroup(Operator operator, String name) {
        PermissionGroup group = groupPort.insertGroup(name, Instant.now())
                .orElseThrow(() -> new PermissionConflictException("이미 있는 그룹 이름입니다: " + name));
        recordChange(operator, PermissionChangeAction.CREATE_GROUP, group, null, null, null, null);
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
        save(new PermissionChange(null, Instant.now(), operator.username(), operator.displayName(), operator.clientIp(),
                PermissionChangeAction.RENAME_GROUP, group.id(), group.name(), null, null, null, null,
                null, null, newName));
        return new PermissionGroup(group.id(), newName, group.createdAt(), group.allowNormal(), group.allowTranscoding());
    }

    @Override
    @Transactional
    public void deleteGroup(Operator operator, long groupId) {
        PermissionGroup group = lockGroup(groupId);
        if (groupPort.hasMembers(groupId)) {
            throw new PermissionConflictException("그룹에 사람이 남아 있습니다. 먼저 모두 빼 주세요: " + group.name());
        }
        groupPort.deleteGroup(groupId);
        recordChange(operator, PermissionChangeAction.DELETE_GROUP, group, null, null, null, null);
    }

    @Override
    @Transactional
    public PermissionGroup changeUploadModes(Operator operator, long groupId, boolean allowNormal, boolean allowTranscoding) {
        PermissionGroup group = lockGroup(groupId);
        if (group.allowNormal() == allowNormal && group.allowTranscoding() == allowTranscoding) {
            return group; // 이미 그대로임
        }
        groupPort.saveUploadModes(groupId, allowNormal, allowTranscoding);
        save(new PermissionChange(null, Instant.now(), operator.username(), operator.displayName(), operator.clientIp(),
                PermissionChangeAction.CHANGE_UPLOAD_MODE, group.id(), group.name(), null, null, null, null,
                allowNormal, allowTranscoding, null));
        return new PermissionGroup(group.id(), group.name(), group.createdAt(), allowNormal, allowTranscoding);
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
            recordChange(operator, PermissionChangeAction.ADD_MEMBER, group, username, null, null, null);
        }
    }

    @Override
    @Transactional
    public void removeMember(Operator operator, long groupId, String username) {
        PermissionGroup group = lockGroup(groupId);
        if (groupPort.deleteMember(groupId, username)) {
            recordChange(operator, PermissionChangeAction.REMOVE_MEMBER, group, username, null, null, null);
        }
    }

    // ───────── 폴더 ─────────

    @Override
    @Transactional
    public void allowFolder(Operator operator, long groupId, String folderPath, boolean canUpload, boolean canChange) {
        PermissionGroup group = lockGroup(groupId);

        PermissionChangeAction action = PermissionChangeAction.ALLOW_FOLDER;
        Optional<GroupFolder> before = groupPort.findFolder(groupId, folderPath);
        if (before.isPresent()) {
            if (before.get().canUpload() == canUpload && before.get().canChange() == canChange) {
                return; // 이미 그대로임
            }
            action = PermissionChangeAction.CHANGE_FOLDER;
        }

        groupPort.saveFolder(groupId, folderPath, canUpload, canChange);
        recordChange(operator, action, group, null, folderPath, canUpload, canChange);
    }

    @Override
    @Transactional
    public void disallowFolder(Operator operator, long groupId, String folderPath) {
        PermissionGroup group = lockGroup(groupId);
        if (groupPort.deleteFolder(groupId, folderPath)) {
            recordChange(operator, PermissionChangeAction.DISALLOW_FOLDER, group, null, folderPath, null, null);
        }
    }

    // ───────── 도우미 ─────────

    private PermissionGroup lockGroup(long groupId) {
        return groupPort.lockGroup(groupId)
                .orElseThrow(() -> new PermissionNotFoundException("그룹을 찾을 수 없습니다. (번호 " + groupId + ")"));
    }

    private void recordChange(Operator operator, PermissionChangeAction action, PermissionGroup group,
                              String targetUsername, String folderPath, Boolean canUpload, Boolean canChange) {
        save(new PermissionChange(null, Instant.now(), operator.username(), operator.displayName(),
                operator.clientIp(), action, group.id(), group.name(), targetUsername, folderPath, canUpload, canChange,
                null, null, null));
    }

    private void save(PermissionChange change) {
        changePort.save(change);
        log.info("권한 변경: {} 이(가) 그룹 {} 에 {} (사람 {}, 폴더 {})", change.changedByUsername(), change.groupName(),
                change.action(), change.targetUsername(), change.folderPath());
    }
}
