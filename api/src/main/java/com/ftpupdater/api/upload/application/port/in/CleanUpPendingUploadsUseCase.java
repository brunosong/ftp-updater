package com.ftpupdater.api.upload.application.port.in;

/**
 * [입력 포트] 기한이 지나도록 완료하지 않은 올리기를 정리합니다.
 * 받는 자리에 올라온 파일과 올리는 중 요청을 지웁니다. 진짜 파일과 기록은 건드리지 않습니다.
 */
public interface CleanUpPendingUploadsUseCase {

    /** @return 정리한 요청 수 */
    int cleanUpExpired();
}
