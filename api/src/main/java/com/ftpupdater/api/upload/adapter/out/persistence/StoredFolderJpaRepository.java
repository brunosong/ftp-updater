package com.ftpupdater.api.upload.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

interface StoredFolderJpaRepository extends JpaRepository<StoredFolderJpaEntity, Long> {

    boolean existsByPath(String path);

    List<StoredFolderJpaEntity> findByParentPathOrderByPath(String parentPath);

    /** 주어진 폴더 중 하위 폴더가 있는 폴더들 (= 누군가의 parentPath 인 폴더) */
    /** 폴더 자신과 그 아래 모든 폴더. children 은 "/a/사진/%" 같은 LIKE 패턴 */
    @Query("select f from StoredFolderJpaEntity f where f.path = :path or f.path like :children escape '\\'")
    List<StoredFolderJpaEntity> findSelfAndInside(@Param("path") String path, @Param("children") String children);

    @Query("select distinct f.parentPath from StoredFolderJpaEntity f where f.parentPath in :folderPaths")
    List<String> findParentsAmong(@Param("folderPaths") List<String> folderPaths);

    // ───────── 저장소 점검용 ─────────

    /** 경로순으로 afterPath 다음 폴더 하나 (UNIQUE (path) 인덱스를 따라 한 칸만 읽음) */
    @NativeQuery("select path from stored_folder where path > :afterPath order by path limit 1")
    Optional<String> findNextPath(@Param("afterPath") String afterPath);

    /** 없을 때만 넣습니다. 넣었으면 1, 이미 있었으면 0 */
    @Modifying
    @NativeQuery("""
            insert into stored_folder (path, parent_path) values (:path, :parentPath)
            on conflict (path) do nothing
            """)
    int insertIfAbsent(@Param("path") String path, @Param("parentPath") String parentPath);

    /** 이 DB 의 글자 정렬 규칙 (예: C, ko_KR.UTF-8) */
    @NativeQuery("select datcollate from pg_database where datname = current_database()")
    String findDatabaseCollation();
}
