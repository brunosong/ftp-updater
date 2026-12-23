package com.ftpupdater.api.permission;

/** 폴더 권한이 없음 → 403. 파일이나 폴더가 정말 있는지는 알려주지 않습니다. */
public class FolderAccessDeniedException extends RuntimeException {

    public FolderAccessDeniedException(String folderPath, FolderAction action) {
        super("이 폴더에서 " + action.text() + " 권한이 없습니다: " + folderPath + " (관리자에게 요청하세요)");
    }
}
