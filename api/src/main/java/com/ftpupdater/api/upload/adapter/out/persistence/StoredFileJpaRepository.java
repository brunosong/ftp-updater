package com.ftpupdater.api.upload.adapter.out.persistence;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

interface StoredFileJpaRepository extends JpaRepository<StoredFileJpaEntity, Long> {

    Optional<StoredFileJpaEntity> findByFolderPathAndFileName(String folderPath, String fileName);

    /**
     * 폴더 안의 파일을 이름순으로: 첫 페이지 / 이 이름 "다음" 것부터. (키셋 페이징)
     * OFFSET(몇 번째부터) 방식과 달리, 뒤쪽 페이지로 가도 느려지지 않습니다.
     * 두 메서드로 나눈 이유: "afterName 이 없으면 무시" 를 한 쿼리에 넣으면 DB 가 인덱스 범위 읽기를 잘 못 합니다.
     */
    List<StoredFileJpaEntity> findByFolderPathOrderByFileName(String folderPath, Limit limit);

    List<StoredFileJpaEntity> findByFolderPathAndFileNameGreaterThanOrderByFileName(String folderPath, String afterName,
                                                                                    Limit limit);

    /** 폴더마다 파일 수. 결과 한 줄 = (폴더, 파일 수) */
    @Query("""
            select f.folderPath as folderPath, count(f) as fileCount
            from StoredFileJpaEntity f
            where f.folderPath in :folderPaths
            group by f.folderPath
            """)
    List<FolderFileCount> countByFolder(@Param("folderPaths") List<String> folderPaths);

    /** countByFolder 결과 한 줄 */
    interface FolderFileCount {
        String getFolderPath();

        long getFileCount();
    }

    /** 폴더 안의 모든 파일 (하위 폴더까지). children 은 "/a/사진/%" 같은 LIKE 패턴 */
    @Query("""
            select f from StoredFileJpaEntity f
            where f.folderPath = :folderPath or f.folderPath like :children escape '\\'
            order by f.folderPath, f.fileName
            """)
    List<StoredFileJpaEntity> findAllInside(@Param("folderPath") String folderPath, @Param("children") String children);

    @Modifying
    @Query("delete from StoredFileJpaEntity f where f.folderPath = :folderPath and f.fileName = :fileName")
    int deleteFile(@Param("folderPath") String folderPath, @Param("fileName") String fileName);

    // ───────── 저장소 점검용 ─────────

    /** 폴더 안에서 이름이 names 중 하나인 파일들 (UNIQUE (folder_path, file_name) 인덱스를 탐) */
    List<StoredFileJpaEntity> findByFolderPathAndFileNameIn(String folderPath, Collection<String> fileNames);

    /**
     * 없을 때만 넣습니다. 넣었으면 1, 이미 있었으면 0.
     * "있나 보고 넣기" 사이에 누가 같은 파일을 올렸어도 그 줄을 덮어쓰지 않고, 오류도 나지 않습니다.
     */
    @Modifying
    @NativeQuery("""
            insert into stored_file (folder_path, file_name, file_size, modified_at, uploaded_by)
            values (:folderPath, :fileName, :fileSize, :modifiedAt, null)
            on conflict (folder_path, file_name) do nothing
            """)
    int insertIfAbsent(@Param("folderPath") String folderPath, @Param("fileName") String fileName,
                       @Param("fileSize") long fileSize, @Param("modifiedAt") Instant modifiedAt);
}
