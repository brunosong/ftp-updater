package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.domain.PendingDelete;

import java.time.Instant;
import java.util.List;

/**
 * [출력 포트] 지우는 중인 요청(DB 의 pending_delete) 저장·읽기·지우기.
 */
public interface PendingDeletePort {

    void save(PendingDelete pendingDelete);

    /**
     * 요청 줄을 지웁니다. (파일이 아니라 "지우는 중" 표의 줄)
     *
     * @return 지웠으면 true, 이미 없었으면 false. 서버 여러 대가 동시에 마무리해도 한쪽만 true 입니다.
     */
    boolean remove(String deleteId);

    /** time 보다 먼저 요청한 것을 오래된 것부터 limit 개 */
    List<PendingDelete> findRequestedBefore(Instant time, int limit);
}
