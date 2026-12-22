package com.ftpupdater.api.upload.application.port.in;

import java.time.Instant;

/**
 * 올리기 시작 결과.
 *
 * @param direct    true: 아래 주소로 저장소에 직접 올리고 완료를 알려 주세요.
 *                  false: 이 서버는 직접 올리기를 못 합니다 (저장소가 SFTP 이거나, 올리기를 FTP 로 하는 설정). 예전처럼 서버로 보내세요. (나머지 칸은 null)
 * @param uploadId  업로드 번호. 완료를 알릴 때 씁니다.
 * @param uploadUrl 허가증 주소 (HTTP PUT). 주소 자체가 열쇠라서 로그에 남기지 않습니다.
 * @param expiresAt 이 시각이 지나면 주소를 쓸 수 없습니다
 */
public record StartedUpload(boolean direct, String uploadId, String uploadUrl, Instant expiresAt) {

    public static StartedUpload relayOnly() {
        return new StartedUpload(false, null, null, null);
    }

    public static StartedUpload direct(String uploadId, String uploadUrl, Instant expiresAt) {
        return new StartedUpload(true, uploadId, uploadUrl, expiresAt);
    }

    /** 실수로 로그에 찍혀도 주소(열쇠)가 드러나지 않게 */
    @Override
    public String toString() {
        return "StartedUpload[direct=" + direct + ", uploadId=" + uploadId + ", uploadUrl=(숨김), expiresAt=" + expiresAt + "]";
    }
}
