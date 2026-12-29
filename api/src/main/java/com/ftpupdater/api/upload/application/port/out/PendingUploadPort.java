package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.domain.FinishingUpload;
import com.ftpupdater.api.upload.domain.PendingUpload;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * [출력 포트] 올리는 중인 요청(DB 의 pending_upload) 저장·읽기·지우기.
 */
public interface PendingUploadPort {

    void save(PendingUpload pendingUpload);

    /** 앱이 올리는 중인 요청. 이미 마무리를 시작했으면 비어 있음 */
    Optional<PendingUpload> find(String uploadId);

    /**
     * "올리는 중"을 "마무리 중"으로 바꾸고, 기록에 넣을 값을 함께 적습니다.
     *
     * @return 바꿨으면 true, 이미 마무리 중이거나 없으면 false.
     *         완료 요청이 동시에 두 번 와도 한 번만 true 가 나옵니다.
     */
    boolean startFinishing(FinishingUpload finishing);

    /** time 보다 먼저 마무리를 시작했는데 아직 끝나지 않은 것을 오래된 것부터 limit 개 */
    List<FinishingUpload> findFinishingBefore(Instant time, int limit);

    /**
     * 지웁니다.
     *
     * @return 지웠으면 true, 이미 없었으면 false.
     *         완료 요청이 동시에 두 번 와도 한 번만 true 가 나와서, 기록이 두 번 남지 않습니다.
     */
    boolean delete(String uploadId);

    /** 앱이 올리는 중인 것 가운데, 기한(expiresAt)이 now 보다 앞인 요청을 오래된 것부터 limit 개 */
    List<PendingUpload> findExpired(Instant now, int limit);
}
