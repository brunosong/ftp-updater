package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.upload.domain.FileAction;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

interface FileRecordJpaRepository extends JpaRepository<FileRecordJpaEntity, Long> {

    /**
     * 기록 검색. 파라미터가 null 이면 그 조건은 건너뜁니다.
     *
     * 페이지 나누기는 "번호(id)가 beforeId 보다 작은 것"으로 합니다. (키셋 페이징)
     * 폴더 조건은 옮기기 기록의 "원래 폴더"(fromFolderPath)도 봅니다. (이 폴더에서 옮겨 나간 것도 나오게)
     * folderChildren, fileNameLike 는 LIKE 검색용 패턴이고, 특수문자(%, _)는 어댑터에서 \ 로 막아서 넘깁니다.
     */
    @Query("""
            select r from FileRecordJpaEntity r
            where (:username is null or r.username = :username)
              and (:folderPath is null
                   or r.folderPath = :folderPath or r.folderPath like :folderChildren escape '\\'
                   or r.fromFolderPath = :folderPath or r.fromFolderPath like :folderChildren escape '\\')
              and (:fileNameLike is null or lower(r.fileName) like :fileNameLike escape '\\')
              and (:action is null or r.action = :action)
              and (:fromTime is null or r.recordedAt >= :fromTime)
              and (:toTime is null or r.recordedAt < :toTime)
              and (:beforeId is null or r.id < :beforeId)
            order by r.id desc
            """)
    List<FileRecordJpaEntity> search(@Param("username") String username,
                                     @Param("folderPath") String folderPath,
                                     @Param("folderChildren") String folderChildren,
                                     @Param("fileNameLike") String fileNameLike,
                                     @Param("action") FileAction action,
                                     @Param("fromTime") Instant fromTime,
                                     @Param("toTime") Instant toTime,
                                     @Param("beforeId") Long beforeId,
                                     Limit limit);
}
