package com.ftpupdater.api.upload.application.port.in;

/**
 * 완료 요청을 받았는데 저장소에 파일이 없거나, 크기가 앱이 알려 준 것과 다를 때.
 * 서버는 앱의 "다 올렸어요" 를 믿지 않고 저장소에 직접 확인합니다.
 */
public class UploadNotReceivedException extends RuntimeException {

    public UploadNotReceivedException(String message) {
        super(message);
    }
}
