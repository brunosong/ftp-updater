package com.ftpupdater.api.upload.application.port.in;

/**
 * [입력 포트] 중간에 끊긴 지우기를 마무리합니다. 파일이 정말 지워졌으면 빠진 기록을 채웁니다.
 */
public interface FinishPendingDeletesUseCase {

    /** @return 채운 기록 수 */
    int finishPending();
}
