package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.upload.domain.StoredFile;

import java.util.List;

/**
 * [입력 포트] 폴더·파일 목록 보기.
 * 저장소(SFTP)에 직접 가지 않고, 서버 DB에 있는 파일 목록에서 읽습니다. (빠르고 저장소에 부담이 없음)
 */
public interface BrowseFilesUseCase {

    /** parentPath 바로 아래 폴더들 (이름순). 맨 위는 "/" */
    List<FolderSummary> listChildFolders(String parentPath);

    /**
     * folderPath 안의 파일을 이름순으로 size 개까지.
     * 다음 페이지는 지난 결과의 마지막 파일 이름을 afterName 으로 넘깁니다. (처음이면 null)
     */
    List<StoredFile> listFiles(String folderPath, String afterName, int size);
}
