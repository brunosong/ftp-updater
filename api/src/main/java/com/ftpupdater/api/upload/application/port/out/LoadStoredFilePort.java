package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.domain.StoredFile;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * [출력 포트] 파일 목록(DB) 읽기.
 */
public interface LoadStoredFilePort {

    /** parentPath 바로 아래 폴더 경로들 (이름순) */
    List<String> findChildFolderPaths(String parentPath);

    /** 폴더마다 바로 안의 파일 수 (파일이 없는 폴더는 빠져 있음) */
    Map<String, Long> countFilesByFolder(List<String> folderPaths);

    /** 주어진 폴더 중 하위 폴더가 있는 것들 */
    Set<String> findFoldersHavingChildren(List<String> folderPaths);

    /** 폴더 안의 파일을 이름순으로 size 개. afterName 이 있으면 그 이름 다음부터 */
    List<StoredFile> findFiles(String folderPath, String afterName, int size);

    /** 파일 하나. 없으면 빈 값 */
    Optional<StoredFile> findFile(String folderPath, String fileName);

    /** 폴더가 목록에 있는지 */
    boolean folderExists(String folderPath);

    /** 폴더 안의 모든 파일 (하위 폴더 안의 파일까지) */
    List<StoredFile> findAllFilesInside(String folderPath);
}
