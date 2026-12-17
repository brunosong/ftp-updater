package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.domain.StoredFile;

/**
 * [출력 포트] 파일 목록(DB) 고치기.
 */
public interface SaveStoredFilePort {

    /** 파일을 목록에 넣습니다. 이미 있으면 크기·시각·올린 사람을 바꿉니다. 폴더가 목록에 없으면 함께 넣습니다. */
    void saveFile(StoredFile file);

    /** 파일을 목록에서 뺍니다. */
    void deleteFile(String folderPath, String fileName);

    /** 파일 하나를 다른 폴더로 옮깁니다. 옮겨 갈 폴더가 목록에 없으면 함께 넣습니다. */
    void moveFile(String folderPath, String fileName, String targetFolderPath);

    /** 폴더를 통째로 옮깁니다. 그 안의 하위 폴더와 파일의 경로도 모두 바꿉니다. (예: /a/사진 → /b/사진) */
    void moveFolder(String folderPath, String newFolderPath);
}
