package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.domain.StoredFile;

import java.util.Collection;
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

    // ───────── 저장소 점검용 ─────────

    /** 폴더 안에서 이름이 names 중 하나인 파일들. 결과: 이름 → 파일 (목록에 없는 이름은 빠짐) */
    Map<String, StoredFile> findFilesNamed(String folderPath, Collection<String> names);

    /** 경로순으로 afterPath 다음 폴더 하나. 없으면 빈 값 (맨 위 "/" 는 폴더 표에 없음) */
    Optional<String> findNextFolderPath(String afterPath);

    /**
     * 목록 DB 가 이름을 "UTF-8 바이트 순"으로 정렬하나 (DB 정렬 규칙이 C 인가).
     * 저장소(S3)의 이름순과 같아야 저장소 점검 2단계에서 둘을 나란히 맞춰 볼 수 있습니다.
     */
    boolean sortsNamesByByteOrder();
}
