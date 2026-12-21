package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.upload.domain.ScanKind;
import com.ftpupdater.api.upload.domain.StorageMismatch;
import com.ftpupdater.api.upload.domain.StorageScan;

import java.util.List;

/**
 * [입력 포트] 저장소 점검 (관리자 페이지).
 *
 *   초기 가져오기(IMPORT): 저장소에 이미 있던 파일을 목록에 넣음
 *   대사(RECONCILE)       : 저장소와 목록이 어긋난 곳을 찾아 알림 (목록은 고치지 않음)
 *
 * 시작하면 작업만 만들고 바로 돌아옵니다. 실제로 훑는 일은 뒤에서 조금씩 합니다. (RunStorageScanUseCase)
 * 한 번에 한 작업만 합니다.
 */
public interface StorageScanUseCase {

    /**
     * @param startedBy 누가: 관리자 아이디 (토큰에서)
     * @throws StorageScanNotSupportedException 이 저장소·DB 에서는 할 수 없음
     * @throws StorageScanAlreadyRunningException 끝나지 않은 작업이 이미 있음
     */
    StorageScan start(ScanKind kind, String startedBy);

    /** 최근 작업들 (최근 것부터) */
    List<StorageScan> findRecent();

    /** 작업 하나. 없으면 StorageScanNotFoundException */
    StorageScan find(long scanId);

    /** 작업에서 찾은 어긋난 곳 (번호순, 나눠서) */
    List<StorageMismatch> findMismatches(long scanId, Long afterId, int size);
}
