package com.ftpupdater.admin.permission.application;

import com.ftpupdater.admin.permission.application.port.in.BrowsePermissionUseCase;
import com.ftpupdater.admin.permission.application.port.out.PermissionChangePort;
import com.ftpupdater.admin.permission.application.port.out.PermissionGroupPort;
import com.ftpupdater.admin.permission.domain.GroupFolder;
import com.ftpupdater.admin.permission.domain.GroupMember;
import com.ftpupdater.admin.permission.domain.PermissionChange;
import com.ftpupdater.admin.permission.domain.PermissionChangeKind;
import com.ftpupdater.admin.permission.domain.PermissionGroup;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * [유스케이스 구현] 그룹과 권한 보기.
 */
@Service
class BrowsePermissionService implements BrowsePermissionUseCase {

    private final PermissionGroupPort groupPort;
    private final PermissionChangePort changePort;

    BrowsePermissionService(PermissionGroupPort groupPort, PermissionChangePort changePort) {
        this.groupPort = groupPort;
        this.changePort = changePort;
    }

    @Override
    public List<PermissionGroup> listGroups(String afterName, int size) {
        return groupPort.findGroups(afterName, size);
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
    public List<GroupFolder> listFolders(long groupId, String afterPath, int size) {
        return groupPort.findFolders(groupId, afterPath, size);
    }

    @Override
    public List<PermissionChange> listChanges(PermissionChangeKind kind, Long groupId, Long beforeId, int size) {
        return changePort.find(kind, groupId, beforeId, size);
    }
}
