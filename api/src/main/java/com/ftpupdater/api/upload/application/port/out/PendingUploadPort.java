package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.domain.PendingUpload;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * [출력 포트] 올리는 중인 요청(DB 의 pending_upload) 저장·읽기·지우기.
 */
public interface PendingUploadPort {

    void save(PendingUpload pendingUpload);

    Optional<PendingUpload> find(String uploadId);

    /**
     * 지웁니다.
     *
     * @return 지웠으면 true, 이미 없었으면 false.
     *         완료 요청이 동시에 두 번 와도 한 번만 true 가 나와서, 기록이 두 번 남지 않습니다.
     */
    boolean delete(String uploadId);

    /** 기한(expiresAt)이 now 보다 앞인 요청을 오래된 것부터 limit 개 */
    List<PendingUpload> findExpired(Instant now, int limit);
}
