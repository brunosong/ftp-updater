package com.ftpupdater.api.download.adapter.in.web;

import com.ftpupdater.api.download.application.port.in.StartedDownload;
import java.time.Instant;

/**
 * 내려받기 시작 응답 (JSON)
 *
 * @param direct      true: downloadUrl 로 저장소에서 바로 GET 하세요. 기록은 이미 남았습니다.
 *                    false: 이 서버는 직접 내려받기를 못 합니다. 예전처럼 GET /api/files/content 로 받으세요.
 * @param downloadUrl 허가증 주소. 주소 자체가 열쇠입니다.
 * @param expiresAt   주소로 받기를 시작할 수 있는 마지막 시각 (UTC)
 * @param fileSize    받을 파일 크기 (바이트). 다 받았는지 확인하는 데 씁니다.
 */
record StartDownloadResponse(boolean direct, String downloadUrl, Instant expiresAt, Long fileSize) {

    static StartDownloadResponse from(StartedDownload started) {
        return new StartDownloadResponse(started.direct(), started.downloadUrl(), started.expiresAt(), started.fileSize());
    }

    /** 실수로 로그에 찍혀도 주소(열쇠)가 드러나지 않게 */
    @Override
    public String toString() {
        return "StartDownloadResponse[direct=" + direct + ", downloadUrl=(숨김), expiresAt=" + expiresAt + ", fileSize=" + fileSize + "]";
    }
}
