package com.ftpupdater.admin.permission.application.port.in;

import com.ftpupdater.admin.permission.domain.GroupFolder;
import com.ftpupdater.admin.permission.domain.GroupMember;
import com.ftpupdater.admin.permission.domain.PermissionChange;
import com.ftpupdater.admin.permission.domain.PermissionChangeKind;
import com.ftpupdater.admin.permission.domain.PermissionGroup;

import java.util.List;

/**
 * [입력 포트] 그룹과 권한 보기. 모두 나눠서 가져옵니다. (키셋 페이징)
 * after..., before... 는 지난 쪽의 마지막 값. 첫 쪽이면 null
 */
public interface BrowsePermissionUseCase {

    /** 이름순 */
    List<PermissionGroup> listGroups(String afterName, int size);

    /** 이 사람이 속한 그룹. 이름순 */
    List<PermissionGroup> listGroupsOfUser(String username, String afterName, int size);

    /** 아이디순 */
    List<GroupMember> listMembers(long groupId, String afterUsername, int size);

    /** 경로순 */
    List<GroupFolder> listFolders(long groupId, String afterPath, int size);

    /** 최근 것부터. kind 가 null 이면 모든 종류, groupId 가 null 이면 모든 그룹(지운 그룹 포함) */
    List<PermissionChange> listChanges(PermissionChangeKind kind, Long groupId, Long beforeId, int size);
}
