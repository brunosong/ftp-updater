package com.ftpupdater.api.upload.application.port.in;

/**
 * [입력 포트] 저장소 점검을 뒤에서 진행하기 (정해진 시각에 부름).
 */
public interface RunStorageScanUseCase {

    /** 끝나지 않은 작업을 한 조각만큼 진행합니다. 할 작업이 없으면 아무 일도 하지 않습니다. */
    void runNextSlice();

    /** 정해진 때(주 1회): 저장소 전체 작업이 돌고 있지 않으면 대사를 새로 시작합니다. ("누가"는 "자동") */
    void startScheduledReconcile();
}
