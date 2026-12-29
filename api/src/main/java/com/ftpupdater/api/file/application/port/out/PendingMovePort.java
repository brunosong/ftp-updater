package com.ftpupdater.api.file.application.port.out;

import com.ftpupdater.api.file.domain.PendingMove;

import java.time.Instant;
import java.util.List;

/**
 * [출력 포트] 옮기는 중인 요청(DB 의 pending_move) 저장·읽기·지우기.
 */
public interface PendingMovePort {

    void save(PendingMove pendingMove);

    /**
     * 요청 줄을 지웁니다. (파일이 아니라 "옮기는 중" 표의 줄)
     *
     * @return 지웠으면 true, 이미 없었으면 false. 서버 여러 대가 동시에 마무리해도 한쪽만 true 입니다.
     */
    boolean remove(String moveId);

    /** time 보다 먼저 요청한 것을 오래된 것부터 limit 개 */
    List<PendingMove> findRequestedBefore(Instant time, int limit);
}
