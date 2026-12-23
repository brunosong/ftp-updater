package com.ftpupdater.api.record.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 기록 저장. 검색은 조건에 따라 쿼리 모양이 달라서 FileRecordPersistenceAdapter 가 직접 만듭니다.
 */
interface FileRecordJpaRepository extends JpaRepository<FileRecordJpaEntity, Long> {
}
