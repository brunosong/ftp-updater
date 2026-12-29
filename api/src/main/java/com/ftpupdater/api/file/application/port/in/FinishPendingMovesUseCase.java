package com.ftpupdater.api.file.application.port.in;

/**
 * [입력 포트] 중간에 끊긴 옮기기를 마무리합니다. 파일이 정말 옮겨졌으면 목록을 맞추고 빠진 기록을 채웁니다.
 */
public interface FinishPendingMovesUseCase {

    /** @return 마무리한 옮기기 수 */
    int finishPending();
}
