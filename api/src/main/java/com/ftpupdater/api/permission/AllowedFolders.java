package com.ftpupdater.api.permission;

import com.ftpupdater.api.common.request.UploadMode;
import java.util.ArrayList;
import java.util.List;

/**
 * 한 사람에게 허용된 폴더들 (속한 그룹들이 가진 권한을 모두 합친 것).
 *
 * 예) "/images/2026" 만 허용됐으면
 *   - "/images/2026", "/images/2026/banner" : 쓸 수 있음
 *   - "/images"                             : 지나가는 길. 트리에 보이지만 안의 파일은 안 보임
 *   - "/images/2025", "/docs"               : 안 보임
 */
public final class AllowedFolders {

    private final List<AllowedFolder> folders;

    public AllowedFolders(List<AllowedFolder> folders) {
        this.folders = List.copyOf(folders);
    }

    /** folderPath 에서 action 을 해도 되나 */
    public boolean allows(String folderPath, FolderAction action) {
        for (AllowedFolder folder : folders) {
            if (isSameOrInside(folderPath, folder.folderPath()) && folder.allows(action)) {
                return true;
            }
        }
        return false;
    }

    /**
     * folderPath 에 mode 접속으로 올려도 되나.
     * 폴더와 접속을 "같은 권한"이 함께 허용해야 합니다. (영상 폴더 권한의 트랜스코딩으로 문서 폴더에 올리지 못하게)
     */
    public boolean allowsUpload(String folderPath, UploadMode mode) {
        for (AllowedFolder folder : folders) {
            if (isSameOrInside(folderPath, folder.folderPath()) && folder.allowsUpload(mode)) {
                return true;
            }
        }
        return false;
    }

    /** 폴더 하나에서라도 쓸 수 있는 접속들. 올릴 수 있는 폴더가 없으면 빈 목록 */
    public List<UploadMode> uploadModes() {
        List<UploadMode> modes = new ArrayList<>();
        for (UploadMode mode : UploadMode.values()) {
            if (folders.stream().anyMatch(folder -> folder.allowsUpload(mode))) {
                modes.add(mode);
            }
        }
        return modes;
    }

    /** 허용된 폴더로 가려면 지나가야 하는 폴더인가 (트리에서 보여줘야 함) */
    public boolean isOnTheWay(String folderPath) {
        for (AllowedFolder folder : folders) {
            if (isSameOrInside(folder.folderPath(), folderPath)) {
                return true;
            }
        }
        return false;
    }

    /** ("/a/b", "/a") → true, ("/ab", "/a") → false. 맨 위 "/" 안에는 모든 폴더가 있음 */
    private static boolean isSameOrInside(String folderPath, String parentPath) {
        if (parentPath.equals("/")) {
            return true;
        }
        return folderPath.equals(parentPath) || folderPath.startsWith(parentPath + "/");
    }
}
