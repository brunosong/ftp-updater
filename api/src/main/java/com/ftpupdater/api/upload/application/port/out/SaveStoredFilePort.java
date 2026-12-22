package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.domain.StoredFile;

import java.util.List;

/**
 * [출력 포트] 파일 목록(DB) 고치기.
 */
public interface SaveStoredFilePort {

    /** 파일을 목록에 넣습니다. 이미 있으면 크기·시각·올린 사람을 바꿉니다. 폴더가 목록에 없으면 함께 넣습니다. */
    void saveFile(StoredFile file);

    /** 파일을 목록에서 뺍니다. 뺐으면 true, 이미 목록에 없었으면 false */
    boolean deleteFile(String folderPath, String fileName);

    /** 파일 하나를 다른 폴더로 옮깁니다. 옮겨 갈 폴더가 목록에 없으면 함께 넣습니다. */
    void moveFile(String folderPath, String fileName, String targetFolderPath);

    /** 폴더를 통째로 옮깁니다. 그 안의 하위 폴더와 파일의 경로도 모두 바꿉니다. (예: /a/사진 → /b/사진) */
    void moveFolder(String folderPath, String newFolderPath);

    /**
     * 목록에 없는 파일만 넣고, 넣은 개수를 돌려줍니다. 이미 있는 파일은 건드리지 않습니다. (초기 가져오기)
     * 폴더가 목록에 없으면 함께 넣습니다.
     * "있나 보고 넣기" 사이에 누가 같은 파일을 올려도, 그 사람의 기록(올린 사람)을 덮어쓰지 않습니다.
     */
    int addFilesIfAbsent(List<StoredFile> files);

    /** 목록에 없는 폴더만 넣습니다. (위 폴더도 없으면 함께) 초기 가져오기에서 저장소의 하위 폴더를 보이게 할 때 */
    void addFoldersIfAbsent(List<String> folderPaths);
}
