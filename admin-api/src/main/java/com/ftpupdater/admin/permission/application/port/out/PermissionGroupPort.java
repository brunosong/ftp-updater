package com.ftpupdater.admin.permission.application.port.out;

import com.ftpupdater.admin.permission.domain.FolderPermission;
import com.ftpupdater.admin.permission.domain.GroupMember;
import com.ftpupdater.admin.permission.domain.PermissionGroup;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * [출력 포트] 그룹, 그룹의 사람, 그룹이 가진 폴더 권한. boolean 을 돌려주는 메서드는 "정말 바뀌었나" 입니다.
 */
public interface PermissionGroupPort {

    /** 같은 이름이 있으면 빈 값 */
    Optional<PermissionGroup> insertGroup(String name, Instant createdAt);

    Optional<PermissionGroup> findGroup(long groupId);

    /**
     * 그룹을 찾고, 트랜잭션이 끝날 때까지 다른 관리자가 이 그룹을 바꾸지 못하게 잠급니다.
     * (둘이 동시에 바꿔도 하나씩 차례로 되어 기록이 실제와 어긋나지 않음)
     */
    Optional<PermissionGroup> lockGroup(long groupId);

    /** 같은 이름의 다른 그룹이 있으면 false. 이때는 트랜잭션을 이어 쓸 수 없으므로 예외를 던져 끝내야 합니다. */
    boolean renameGroup(long groupId, String newName);

    void deleteGroup(long groupId);

    List<PermissionGroup> findGroups(String afterName, int size);

    // ───────── 사람 ─────────

    boolean hasMembers(long groupId);

    boolean userExists(String username);

    boolean insertMember(long groupId, String username);

    boolean deleteMember(long groupId, String username);

    List<GroupMember> findMembers(long groupId, String afterUsername, int size);

    /** 이 사람이 속한 그룹. 이름순 */
    List<PermissionGroup> findGroupsOfUser(String username, String afterName, int size);

    // ───────── 그룹이 가진 권한 ─────────

    boolean insertGrant(long groupId, long permissionId);

    boolean deleteGrant(long groupId, long permissionId);

    /** 이 권한을 가진 그룹이 하나라도 있나 */
    boolean hasGroupsWith(long permissionId);

    /** 이 그룹이 가진 권한. 이름순 */
    List<FolderPermission> findPermissionsOfGroup(long groupId, String afterName, int size);

    /** 이 권한을 가진 그룹. 이름순 */
    List<PermissionGroup> findGroupsWith(long permissionId, String afterName, int size);
}
