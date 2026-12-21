package com.ftpupdater.api.upload.application.port.out;

import java.time.Instant;

/**
 * 앱이 파일을 직접 올릴 곳.
 *
 * @param uploadUrl 허가증 주소. 앱은 이 주소로 HTTP PUT 을 보냅니다. 주소 자체가 열쇠라서 로그에 남기지 않습니다.
 * @param expiresAt 이 시각이 지나면 주소를 쓸 수 없습니다
 */
public record DirectUploadTarget(String uploadUrl, Instant expiresAt) {

    /** 실수로 로그에 찍혀도 주소(열쇠)가 드러나지 않게 */
    @Override
    public String toString() {
        return "DirectUploadTarget[uploadUrl=(숨김), expiresAt=" + expiresAt + "]";
    }
}
