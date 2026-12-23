package com.ftpupdater.admin.permission.application.port.out;

import com.ftpupdater.admin.permission.domain.FolderPermission;
import com.ftpupdater.admin.permission.domain.PermissionFolder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * [출력 포트] 폴더 권한과 거기에 든 폴더.
 */
public interface FolderPermissionPort {

    /** 일반 접속만 허용한 권한을 넣습니다. 같은 이름이 있으면 빈 값 */
    Optional<FolderPermission> insertPermission(String name, Instant createdAt);

    Optional<FolderPermission> findPermission(long permissionId);

    /** 권한을 찾고, 트랜잭션이 끝날 때까지 다른 관리자가 이 권한을 바꾸지 못하게 잠급니다. */
    Optional<FolderPermission> lockPermission(long permissionId);

    /** 같은 이름의 다른 권한이 있으면 false. 이때는 트랜잭션을 이어 쓸 수 없으므로 예외를 던져 끝내야 합니다. */
    boolean renamePermission(long permissionId, String newName);

    void deletePermission(long permissionId);

    void saveUploadModes(long permissionId, boolean allowNormal, boolean allowTranscoding);

    List<FolderPermission> findPermissions(String afterName, int size);

    // ───────── 권한에 든 폴더 ─────────

    Optional<PermissionFolder> findFolder(long permissionId, String folderPath);

    /** 넣거나, 있으면 값을 바꿉니다. */
    void saveFolder(long permissionId, String folderPath, boolean canUpload, boolean canChange);

    /** 정말 뺐으면 true */
    boolean deleteFolder(long permissionId, String folderPath);

    List<PermissionFolder> findFolders(long permissionId, String afterPath, int size);

    /** 파일 목록에 있는 폴더 가운데 parentPath 바로 아래의 것. 경로순. (권한에 넣을 폴더를 고를 때) */
    List<String> findChildFolders(String parentPath, String afterPath, int size);
}
