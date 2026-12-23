package com.ftpupdater.admin.permission.application;

import com.ftpupdater.admin.permission.application.port.in.BrowsePermissionUseCase;
import com.ftpupdater.admin.permission.application.port.in.PermissionNotFoundException;
import com.ftpupdater.admin.permission.application.port.out.FolderPermissionPort;
import com.ftpupdater.admin.permission.application.port.out.PermissionChangePort;
import com.ftpupdater.admin.permission.application.port.out.PermissionGroupPort;
import com.ftpupdater.admin.permission.domain.FolderPermission;
import com.ftpupdater.admin.permission.domain.GroupMember;
import com.ftpupdater.admin.permission.domain.PermissionChange;
import com.ftpupdater.admin.permission.domain.PermissionChangeKind;
import com.ftpupdater.admin.permission.domain.PermissionFolder;
import com.ftpupdater.admin.permission.domain.PermissionGroup;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * [유스케이스 구현] 그룹과 권한 보기.
 */
@Service
class BrowsePermissionService implements BrowsePermissionUseCase {

    private final PermissionGroupPort groupPort;
    private final FolderPermissionPort permissionPort;
    private final PermissionChangePort changePort;

    BrowsePermissionService(PermissionGroupPort groupPort, FolderPermissionPort permissionPort, PermissionChangePort changePort) {
        this.groupPort = groupPort;
        this.permissionPort = permissionPort;
        this.changePort = changePort;
    }

    @Override
    public List<PermissionGroup> listGroups(String afterName, int size) {
        return groupPort.findGroups(afterName, size);
    }

    @Override
    public PermissionGroup getGroup(long groupId) {
        return groupPort.findGroup(groupId)
                .orElseThrow(() -> new PermissionNotFoundException("그룹을 찾을 수 없습니다. (번호 " + groupId + ")"));
    }

    @Override
    public List<PermissionGroup> listGroupsOfUser(String username, String afterName, int size) {
        return groupPort.findGroupsOfUser(username, afterName, size);
    }

    @Override
    public List<GroupMember> listMembers(long groupId, String afterUsername, int size) {
        return groupPort.findMembers(groupId, afterUsername, size);
    }

    @Override
    public List<FolderPermission> listPermissionsOfGroup(long groupId, String afterName, int size) {
        return groupPort.findPermissionsOfGroup(groupId, afterName, size);
    }

    @Override
    public List<FolderPermission> listPermissions(String afterName, int size) {
        return permissionPort.findPermissions(afterName, size);
    }

    @Override
    public FolderPermission getPermission(long permissionId) {
        return permissionPort.findPermission(permissionId)
                .orElseThrow(() -> new PermissionNotFoundException("폴더 권한을 찾을 수 없습니다. (번호 " + permissionId + ")"));
    }

    @Override
    public List<PermissionGroup> listGroupsWith(long permissionId, String afterName, int size) {
        return groupPort.findGroupsWith(permissionId, afterName, size);
    }

    @Override
    public List<PermissionFolder> listFolders(long permissionId, String afterPath, int size) {
        return permissionPort.findFolders(permissionId, afterPath, size);
    }

    @Override
    public List<String> listChildFolders(String parentPath, String afterPath, int size) {
        return permissionPort.findChildFolders(parentPath, afterPath, size);
    }

    @Override
    public List<PermissionChange> listChanges(PermissionChangeKind kind, Long groupId, Long permissionId, Long beforeId, int size) {
        return changePort.find(kind, groupId, permissionId, beforeId, size);
    }
}
