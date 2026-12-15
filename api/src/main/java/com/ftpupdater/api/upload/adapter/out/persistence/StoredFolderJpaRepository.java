package com.ftpupdater.api.upload.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

interface StoredFolderJpaRepository extends JpaRepository<StoredFolderJpaEntity, Long> {

    boolean existsByPath(String path);

    List<StoredFolderJpaEntity> findByParentPathOrderByPath(String parentPath);

    /** 주어진 폴더 중 하위 폴더가 있는 폴더들 (= 누군가의 parentPath 인 폴더) */
    @Query("select distinct f.parentPath from StoredFolderJpaEntity f where f.parentPath in :folderPaths")
    List<String> findParentsAmong(@Param("folderPaths") List<String> folderPaths);

    @Query("select f.path from StoredFolderJpaEntity f")
    List<String> findAllPaths();

    @Modifying
    @Query("delete from StoredFolderJpaEntity f where f.path = :path")
    int deleteByPath(@Param("path") String path);
}
