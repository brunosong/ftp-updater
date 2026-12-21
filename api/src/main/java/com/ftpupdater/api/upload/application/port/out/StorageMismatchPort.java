package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.domain.StorageMismatch;

import java.util.List;

/**
 * [출력 포트] 저장소 점검에서 찾은 어긋난 곳(DB 의 storage_mismatch) 저장·읽기.
 */
public interface StorageMismatchPort {

    void saveAll(List<StorageMismatch> mismatches);

    /** 이 작업에서 찾은 것을 번호순으로 size 개. afterId 가 있으면 그 다음부터 (키셋 페이징) */
    List<StorageMismatch> findByScan(long scanId, Long afterId, int size);

    /** 작업 번호가 scanId 이하인 것을 limit 개까지 지우고, 지운 개수를 돌려줍니다. (오래된 알림 정리) */
    int deleteForScansUpTo(long scanId, int limit);
}
