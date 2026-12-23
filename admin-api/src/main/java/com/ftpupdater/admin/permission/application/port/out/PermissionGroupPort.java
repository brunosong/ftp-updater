package com.ftpupdater.admin.permission.application.port.out;

import com.ftpupdater.admin.permission.domain.GroupFolder;
import com.ftpupdater.admin.permission.domain.GroupMember;
import com.ftpupdater.admin.permission.domain.PermissionGroup;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * [출력 포트] 그룹, 그룹의 사람, 그룹의 폴더. boolean 을 돌려주는 메서드는 "정말 바뀌었나" 입니다.
 */
public interface PermissionGroupPort {

    /** 일반 접속만 허용한 그룹을 넣습니다. 같은 이름이 있으면 빈 값 */
    Optional<PermissionGroup> insertGroup(String name, Instant createdAt);

    /**
     * 그룹을 찾고, 트랜잭션이 끝날 때까지 다른 관리자가 이 그룹을 바꾸지 못하게 잠급니다.
     * (둘이 동시에 바꿔도 하나씩 차례로 되어 기록이 실제와 어긋나지 않음)
     */
    Optional<PermissionGroup> lockGroup(long groupId);

    /** 같은 이름의 다른 그룹이 있으면 false. 이때는 트랜잭션을 이어 쓸 수 없으므로 예외를 던져 끝내야 합니다. */
    boolean renameGroup(long groupId, String newName);

    void deleteGroup(long groupId);

    void saveUploadModes(long groupId, boolean allowNormal, boolean allowTranscoding);

    boolean hasMembers(long groupId);

    boolean userExists(String username);

    boolean insertMember(long groupId, String username);

    boolean deleteMember(long groupId, String username);

    Optional<GroupFolder> findFolder(long groupId, String folderPath);

    /** 넣거나, 있으면 값을 바꿉니다. */
    void saveFolder(long groupId, String folderPath, boolean canUpload, boolean canChange);

    boolean deleteFolder(long groupId, String folderPath);

    List<PermissionGroup> findGroups(String afterName, int size);

    /** 이 사람이 속한 그룹. 이름순 */
    List<PermissionGroup> findGroupsOfUser(String username, String afterName, int size);

    List<GroupMember> findMembers(long groupId, String afterUsername, int size);

    List<GroupFolder> findFolders(long groupId, String afterPath, int size);
}
