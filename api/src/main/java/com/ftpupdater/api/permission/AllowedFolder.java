package com.ftpupdater.api.permission;

/**
 * 허용된 폴더 하나. 이 폴더와 그 아래 폴더 모두에 적용됩니다.
 */
public record AllowedFolder(String folderPath, boolean canUpload, boolean canChange) {

    boolean allows(FolderAction action) {
        return switch (action) {
            case VIEW -> true;
            case UPLOAD -> canUpload;
            case CHANGE -> canChange;
        };
    }
}
