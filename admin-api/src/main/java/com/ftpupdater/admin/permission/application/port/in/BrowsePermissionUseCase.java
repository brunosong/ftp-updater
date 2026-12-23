package com.ftpupdater.admin.permission.application.port.in;

import com.ftpupdater.admin.permission.domain.FolderPermission;
import com.ftpupdater.admin.permission.domain.GroupMember;
import com.ftpupdater.admin.permission.domain.PermissionChange;
import com.ftpupdater.admin.permission.domain.PermissionChangeKind;
import com.ftpupdater.admin.permission.domain.PermissionFolder;
import com.ftpupdater.admin.permission.domain.PermissionGroup;

import java.util.List;

/**
 * [입력 포트] 그룹과 권한 보기. 모두 나눠서 가져옵니다. (키셋 페이징)
 * after..., before... 는 지난 쪽의 마지막 값. 첫 쪽이면 null
 */
public interface BrowsePermissionUseCase {

    /** 이름순 */
    List<PermissionGroup> listGroups(String afterName, int size);

    /** 없으면 PermissionNotFoundException */
    PermissionGroup getGroup(long groupId);

    /** 이 사람이 속한 그룹. 이름순 */
    List<PermissionGroup> listGroupsOfUser(String username, String afterName, int size);

    /** 아이디순 */
    List<GroupMember> listMembers(long groupId, String afterUsername, int size);

    /** 이 그룹이 가진 폴더 권한. 이름순 */
    List<FolderPermission> listPermissionsOfGroup(long groupId, String afterName, int size);

    /** 모든 폴더 권한. 이름순 */
    List<FolderPermission> listPermissions(String afterName, int size);

    /** 없으면 PermissionNotFoundException */
    FolderPermission getPermission(long permissionId);

    /** 이 권한을 가진 그룹. 이름순 */
    List<PermissionGroup> listGroupsWith(long permissionId, String afterName, int size);

    /** 권한에 든 폴더. 경로순 */
    List<PermissionFolder> listFolders(long permissionId, String afterPath, int size);

    /** 파일 목록에 있는 폴더 가운데 parentPath 바로 아래의 것. 경로순. (권한에 넣을 폴더를 고를 때) */
    List<String> listChildFolders(String parentPath, String afterPath, int size);

    /** 최근 것부터. kind 가 null 이면 모든 종류, groupId, permissionId 가 null 이면 모두(지운 것 포함) */
    List<PermissionChange> listChanges(PermissionChangeKind kind, Long groupId, Long permissionId, Long beforeId, int size);
}
