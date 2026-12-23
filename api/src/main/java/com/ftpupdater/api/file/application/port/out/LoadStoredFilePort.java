package com.ftpupdater.api.file.application.port.out;

import com.ftpupdater.api.file.StoredFile;
import com.ftpupdater.api.file.application.port.in.FolderSummary;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * [출력 포트] 파일 목록(DB) 읽기.
 */
public interface LoadStoredFilePort {

    /** parentPath 바로 아래 폴더를 이름순으로 size 개. afterName 이 있으면 그 이름 다음부터 */
    List<FolderSummary> findChildFolders(String parentPath, String afterName, int size);

    /** 위와 같지만 이름이 names 에 있는 폴더만. (볼 수 있는 폴더가 정해져 있는 사람) */
    List<FolderSummary> findChildFoldersNamed(String parentPath, Set<String> names, String afterName, int size);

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
