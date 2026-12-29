package com.ftpupdater.api.upload.application.port.in;

/**
 * [입력 포트] 마무리하다 멈춘 직접 올리기를 이어서 끝냅니다. (서버가 꺼졌거나 저장소·DB 가 끊긴 경우)
 */
public interface FinishStuckUploadsUseCase {

    /** @return 끝내고 기록을 남긴 수 */
    int finishStuck();
}
