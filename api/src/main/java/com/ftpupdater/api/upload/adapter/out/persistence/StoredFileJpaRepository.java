package com.ftpupdater.api.upload.adapter.out.persistence;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

interface StoredFileJpaRepository extends JpaRepository<StoredFileJpaEntity, Long> {

    Optional<StoredFileJpaEntity> findByFolderPathAndFileName(String folderPath, String fileName);

    /**
     * 폴더 안의 파일을 이름순으로. afterName 이 있으면 그 이름 "다음" 것부터. (키셋 페이징)
     * OFFSET(몇 번째부터) 방식과 달리, 뒤쪽 페이지로 가도 느려지지 않습니다.
     */
    @Query("""
            select f from StoredFileJpaEntity f
            where f.folderPath = :folderPath
              and (:afterName is null or f.fileName > :afterName)
            order by f.fileName
            """)
    List<StoredFileJpaEntity> findPage(@Param("folderPath") String folderPath,
                                       @Param("afterName") String afterName,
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
}
