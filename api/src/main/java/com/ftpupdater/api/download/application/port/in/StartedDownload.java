package com.ftpupdater.api.download.application.port.in;

import java.time.Instant;

/**
 * 내려받기 시작 결과.
 *
 * @param direct      true: 아래 주소로 저장소에서 직접 받으세요. 기록은 이미 남았습니다.
 *                    false: 이 서버는 직접 내려받기를 못 합니다 (저장소가 SFTP). 예전처럼 GET /api/files/content 로 받으세요.
 *                    (주소 칸은 null, 기록은 그 요청에서 남깁니다)
 * @param downloadUrl 허가증 주소 (HTTP GET). 주소 자체가 열쇠라서 로그에 남기지 않습니다.
 * @param expiresAt   이 시각이 지나면 주소로 받기를 시작할 수 없습니다
 * @param fileSize    받을 파일 크기 (목록 기준). 앱이 진행 % 를 보이고, 다 받았는지 확인하는 데 씁니다.
 */
public record StartedDownload(boolean direct, String downloadUrl, Instant expiresAt, Long fileSize) {

    public static StartedDownload relayOnly(long fileSize) {
        return new StartedDownload(false, null, null, fileSize);
    }

    public static StartedDownload direct(String downloadUrl, Instant expiresAt, long fileSize) {
        return new StartedDownload(true, downloadUrl, expiresAt, fileSize);
    }

    /** 실수로 로그에 찍혀도 주소(열쇠)가 드러나지 않게 */
    @Override
    public String toString() {
        return "StartedDownload[direct=" + direct + ", downloadUrl=(숨김), expiresAt=" + expiresAt + ", fileSize=" + fileSize + "]";
    }
}
