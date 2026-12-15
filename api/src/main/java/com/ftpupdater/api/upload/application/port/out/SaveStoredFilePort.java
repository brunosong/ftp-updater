package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.domain.StoredFile;

/**
 * [출력 포트] DB의 폴더·파일 목록 바꾸기.
 */
public interface SaveStoredFilePort {

    /** 파일을 넣거나(없으면) 바꿉니다(있으면). 들어 있는 폴더와 그 상위 폴더도 없으면 만듭니다. */
    void saveFile(StoredFile file);

    void deleteFile(String folderPath, String fileName);

    /** 폴더를 만듭니다. 상위 폴더도 없으면 만듭니다. 이미 있으면 아무 일도 안 합니다. */
    void saveFolder(String folderPath);

    /** 폴더와 그 바로 안의 파일들을 목록에서 뺍니다. 뺀 파일 수를 돌려줍니다. */
    int deleteFolder(String folderPath);
}
