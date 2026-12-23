package com.ftpupdater.api.file;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * [공개 입력 포트] 저장소 점검(초기 가져오기, 대사)만 쓰는 목록 기능. 많은 파일을 나눠서 견주어 봅니다.
 * 올리기·내려받기는 FileCatalog 를 씁니다.
 */
public interface FileCatalogForScan {

    /** 폴더 안의 파일을 이름순으로 size 개. afterName 이 있으면 그 이름 다음부터 */
    List<StoredFile> findFiles(String folderPath, String afterName, int size);

    /** 폴더 안에서 이름이 names 중 하나인 파일들. 결과: 이름 → 파일 (목록에 없는 이름은 빠짐) */
    Map<String, StoredFile> findFilesNamed(String folderPath, Collection<String> names);

    /** 경로순으로 afterPath 다음 폴더 하나. 없으면 빈 값 (맨 위 "/" 는 폴더 표에 없음) */
    Optional<String> findNextFolderPath(String afterPath);

    /** 목록 DB 가 이름을 저장소(S3)와 같은 "UTF-8 바이트 순"으로 정렬하나. 아니면 대사를 할 수 없습니다. */
    boolean sortsNamesByByteOrder();

    /** 목록에 없는 파일만 넣고, 넣은 개수를 돌려줍니다. 이미 있는 파일(올린 사람)은 건드리지 않습니다. */
    int addFilesIfAbsent(List<StoredFile> files);

    /** 목록에 없는 폴더만 넣습니다. (위 폴더도 없으면 함께) */
    void addFoldersIfAbsent(List<String> folderPaths);
}
