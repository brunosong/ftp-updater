package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.upload.domain.UploadStatus;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

interface UploadRecordJpaRepository extends JpaRepository<UploadRecordJpaEntity, Long> {

    /** 이 파일의 성공한 기록 중 가장 최근 것 (업로드든 삭제든) */
    Optional<UploadRecordJpaEntity> findFirstByFolderPathAndFileNameAndStatusOrderByIdDesc(
            String folderPath, String fileName, UploadStatus status);

    /**
     * 업로드 기록 검색. 파라미터가 null 이면 그 조건은 건너뜁니다.
     *
     * 페이지 나누기는 "번호(id)가 beforeId 보다 작은 것"으로 합니다. (키셋 페이징)
     * OFFSET 방식과 달리 기록이 수백만 건이 되어도 뒤쪽 페이지가 느려지지 않습니다.
     *
     * folderChildren, fileNameLike 는 LIKE 검색용 패턴이고, 특수문자(%, _)는 어댑터에서 \ 로 막아서 넘깁니다.
     */
    @Query("""
            select r from UploadRecordJpaEntity r
            where (:username is null or r.username = :username)
              and (:folderPath is null or r.folderPath = :folderPath or r.folderPath like :folderChildren escape '\\')
              and (:fileNameLike is null or lower(r.fileName) like :fileNameLike escape '\\')
              and (:fromTime is null or r.startedAt >= :fromTime)
              and (:toTime is null or r.startedAt < :toTime)
              and (:beforeId is null or r.id < :beforeId)
            order by r.id desc
            """)
    List<UploadRecordJpaEntity> search(@Param("username") String username,
                                       @Param("folderPath") String folderPath,
                                       @Param("folderChildren") String folderChildren,
                                       @Param("fileNameLike") String fileNameLike,
                                       @Param("fromTime") Instant fromTime,
                                       @Param("toTime") Instant toTime,
                                       @Param("beforeId") Long beforeId,
                                       Limit limit);
}
