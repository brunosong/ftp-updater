package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.domain.StoredFile;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * [출력 포트] DB의 폴더·파일 목록 읽기.
 */
public interface LoadStoredFilePort {

    /** parentPath 바로 아래 폴더 경로들 (이름순) */
    List<String> findChildFolderPaths(String parentPath);

    /** 폴더마다 바로 안에 있는 파일 수. 파일이 없는 폴더는 결과에 없습니다. */
    Map<String, Long> countFilesByFolder(List<String> folderPaths);

    /** 주어진 폴더 중 하위 폴더가 있는 폴더들 */
    Set<String> findFoldersHavingChildren(List<String> folderPaths);

    /** 폴더 안의 파일을 이름순으로, afterName 다음부터 size 개 (키셋 페이징) */
    List<StoredFile> findFiles(String folderPath, String afterName, int size);

    /** 폴더 안의 파일 전부 (동기화에서 비교할 때) */
    List<StoredFile> findAllFiles(String folderPath);

    /** 이 폴더에 이 이름의 파일이 있는지 */
    boolean existsFile(String folderPath, String fileName);

    /** DB에 있는 모든 폴더 경로 (동기화에서 사라진 폴더를 찾을 때) */
    List<String> findAllFolderPaths();
}
