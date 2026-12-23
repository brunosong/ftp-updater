package com.ftpupdater.api.scan.application.port.in;

import com.ftpupdater.api.scan.domain.ScanKind;
import com.ftpupdater.api.scan.domain.StorageMismatch;
import com.ftpupdater.api.scan.domain.StorageScan;
import java.util.List;

/**
 * [입력 포트] 저장소 점검 (관리자 페이지).
 *
 *   초기 가져오기(IMPORT): 저장소에 이미 있던 파일을 목록에 넣음
 *   대사(RECONCILE)       : 저장소와 목록이 어긋난 곳을 찾아 알림 (목록은 고치지 않음)
 *
 * 범위: 저장소 전체, 또는 폴더 하나(그 폴더 바로 안의 파일과 하위 폴더 이름만).
 *
 * 저장소 전체는 작업만 만들고 바로 돌아옵니다. 실제로 훑는 일은 뒤에서 조금씩 합니다. (RunStorageScanUseCase)
 * 폴더 하나는 첫 조각(2만 개)을 바로 하고 돌아옵니다. 보통 그걸로 끝나서, 누른 사람이 바로 결과를 봅니다.
 * 같은 범위에는 한 번에 한 작업만 합니다. (전체 하나와 폴더 작업들은 같이 돌 수 있음)
 */
public interface StorageScanUseCase {

    /**
     * @param folderPath null 이면 저장소 전체, 있으면 그 폴더 하나
     * @param startedBy  누가: 로그인한 사람 아이디 (토큰에서)
     * @return 시작한 작업. 폴더 하나면 첫 조각을 마친 뒤의 모습 (대개 이미 DONE)
     * @throws StorageScanNotSupportedException 이 저장소·DB 에서는 할 수 없음
     * @throws StorageScanAlreadyRunningException 같은 범위에 끝나지 않은 작업이 이미 있음
     */
    StorageScan start(ScanKind kind, String folderPath, String startedBy);

    /**
     * 데스크톱의 [폴더 갱신]: 폴더 하나 가져오기. 그 폴더를 볼 권한이 있어야 합니다. (없으면 FolderAccessDeniedException)
     * 관리자 페이지의 점검(start)은 저장소를 관리하는 일이라 폴더 권한을 보지 않습니다.
     */
    StorageScan importFolder(String folderPath, String startedBy);

    /** 최근 작업들 (최근 것부터) */
    List<StorageScan> findRecent();

    /** 작업 하나. 없으면 StorageScanNotFoundException */
    StorageScan find(long scanId);

    /** 작업에서 찾은 어긋난 곳 (번호순, 나눠서) */
    List<StorageMismatch> findMismatches(long scanId, Long afterId, int size);
}
