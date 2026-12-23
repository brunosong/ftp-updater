package com.ftpupdater.api.file.application.port.in;

import com.ftpupdater.api.file.StoredFile;
import java.util.List;

/**
 * [입력 포트] 폴더·파일 목록 보기.
 * 저장소(SFTP)에 직접 가지 않고, 서버 DB에 적어 둔 목록에서 읽습니다. (빠르고 저장소에 부담이 없음)
 */
public interface BrowseFilesUseCase {

    /**
     * parentPath 바로 아래 폴더 중 username 이 볼 수 있는 것을 이름순으로 size 개까지. 맨 위는 "/"
     * 다음 페이지는 지난 결과의 마지막 폴더 이름을 afterName 으로 넘깁니다. (처음이면 null)
     */
    List<FolderSummary> listChildFolders(String username, String parentPath, String afterName, int size);

    /**
     * folderPath 안의 파일을 이름순으로 size 개까지.
     * 다음 페이지는 지난 결과의 마지막 파일 이름을 afterName 으로 넘깁니다. (처음이면 null)
     * 볼 권한이 없으면 FolderAccessDeniedException
     */
    List<StoredFile> listFiles(String username, String folderPath, String afterName, int size);
}
