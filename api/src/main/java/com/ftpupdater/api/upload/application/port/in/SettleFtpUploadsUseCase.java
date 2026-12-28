package com.ftpupdater.api.upload.application.port.in;

import java.time.Instant;

/**
 * [입력 포트] 완료를 알리지 못한 FTP 올리기를 서버가 저장소에서 확인해 기록합니다.
 * (앱이 꺼졌거나, 네트워크가 끊겼거나, 올리는 동안 로그인이 만료된 경우)
 */
public interface SettleFtpUploadsUseCase {

    /**
     * @param now 지금 시각
     * @return 새로 남긴 기록 수
     */
    int settle(Instant now);
}
