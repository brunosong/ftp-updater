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
}
