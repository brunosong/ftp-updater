package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.application.port.in.StartedUpload;

import java.time.Instant;

/**
 * 올리기 시작 응답 (JSON)
 *
 * @param direct    true: uploadUrl 로 파일을 PUT 한 뒤 POST /api/uploads/{uploadId}/complete 를 부르세요.
 *                  false: 이 서버는 직접 올리기를 못 합니다. 예전처럼 PUT /api/files 로 서버에 보내세요.
 * @param uploadId  업로드 번호
 * @param uploadUrl 허가증 주소 (이 주소로 저장소에 직접 PUT). 주소 자체가 열쇠입니다.
 * @param expiresAt 주소를 쓸 수 있는 마지막 시각 (UTC)
 */
record StartUploadResponse(boolean direct, String uploadId, String uploadUrl, Instant expiresAt) {

    static StartUploadResponse from(StartedUpload started) {
        return new StartUploadResponse(started.direct(), started.uploadId(), started.uploadUrl(), started.expiresAt());
    }

    /** 실수로 로그에 찍혀도 주소(열쇠)가 드러나지 않게 */
    @Override
    public String toString() {
        return "StartUploadResponse[direct=" + direct + ", uploadId=" + uploadId + ", uploadUrl=(숨김), expiresAt=" + expiresAt + "]";
    }
}
