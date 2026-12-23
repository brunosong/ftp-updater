package com.ftpupdater.api.permission;

import com.ftpupdater.api.common.request.UploadMode;

/**
 * [공개 입력 포트] 폴더 권한 확인.
 *
 * 파일을 다루는 유스케이스(목록, 올리기, 내려받기, 옮기기, 삭제, 폴더 갱신)는 맨 먼저 이것을 부릅니다.
 * 새 파일 기능을 만들 때도 잊지 마세요. 컨트롤러가 아니라 유스케이스에서 부르는 이유는, 들어오는 길이 늘어도 빠지지 않게 하려는 것입니다.
 */
public interface FolderAccess {

    /** 해도 되는지 확인합니다. 안 되면 FolderAccessDeniedException (→ 403) */
    void check(String username, String folderPath, FolderAction action);

    /** 이 폴더에 이 접속(일반/트랜스코딩)으로 올려도 되는지 확인합니다. 올리기는 check 대신 이것을 부릅니다. */
    void checkUpload(String username, String folderPath, UploadMode mode);

    /** 이 사람에게 허용된 폴더들. 목록에서 안 보일 폴더를 거를 때 씁니다. */
    AllowedFolders allowedFoldersOf(String username);
}
