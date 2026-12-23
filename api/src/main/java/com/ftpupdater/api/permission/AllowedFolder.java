package com.ftpupdater.api.permission;

import com.ftpupdater.api.common.request.UploadMode;

/**
 * 허용된 폴더 하나. 이 폴더와 그 아래 폴더 모두에 적용됩니다.
 *
 * @param allowNormal      이 폴더를 허용한 그룹이 일반 접속으로 올릴 수 있는지
 * @param allowTranscoding 이 폴더를 허용한 그룹이 트랜스코딩 접속으로 올릴 수 있는지
 */
public record AllowedFolder(String folderPath, boolean canUpload, boolean canChange,
                            boolean allowNormal, boolean allowTranscoding) {

    boolean allows(FolderAction action) {
        return switch (action) {
            case VIEW -> true;
            case UPLOAD -> canUpload;
            case CHANGE -> canChange;
        };
    }

    boolean allowsUpload(UploadMode mode) {
        return canUpload && switch (mode) {
            case NORMAL -> allowNormal;
            case TRANSCODING -> allowTranscoding;
        };
    }
}
