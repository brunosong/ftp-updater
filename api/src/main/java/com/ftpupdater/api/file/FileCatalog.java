package com.ftpupdater.api.file;

import java.util.Optional;

/**
 * [공개 입력 포트] 파일 목록(DB) 보기와 넣기. 올리기·내려받기가 씁니다.
 * 목록에서 빼기와 옮기기는 여기에 없습니다. 기록과 함께 해야 해서 file 모듈만 합니다.
 */
public interface FileCatalog {

    /** 파일 하나. 목록에 없으면 빈 값 */
    Optional<StoredFile> findFile(String folderPath, String fileName);

    /** 파일을 목록에 넣습니다. 이미 있으면 크기·시각·올린 사람을 바꿉니다. 폴더가 목록에 없으면 함께 넣습니다. */
    void saveFile(StoredFile file);
}
