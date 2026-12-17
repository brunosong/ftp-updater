package com.ftpupdater.api.upload.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

interface StoredFolderJpaRepository extends JpaRepository<StoredFolderJpaEntity, Long> {

    boolean existsByPath(String path);

    List<StoredFolderJpaEntity> findByParentPathOrderByPath(String parentPath);

    /** 주어진 폴더 중 하위 폴더가 있는 폴더들 (= 누군가의 parentPath 인 폴더) */
    /** 폴더 자신과 그 아래 모든 폴더. children 은 "/a/사진/%" 같은 LIKE 패턴 */
    @Query("select f from StoredFolderJpaEntity f where f.path = :path or f.path like :children escape '\\'")
    List<StoredFolderJpaEntity> findSelfAndInside(@Param("path") String path, @Param("children") String children);

    @Query("select distinct f.parentPath from StoredFolderJpaEntity f where f.parentPath in :folderPaths")
    List<String> findParentsAmong(@Param("folderPaths") List<String> folderPaths);
}
