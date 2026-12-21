package com.ftpupdater.api.upload.application.port.in;

/** 완료하려는 올리기 요청이 없을 때 (번호가 틀림, 이미 완료됨, 기한이 지나 정리됨) */
public class UploadNotFoundException extends RuntimeException {

    public UploadNotFoundException(String uploadId) {
        super("올리기 요청을 찾을 수 없습니다. 이미 완료했거나 기한이 지났을 수 있습니다: " + uploadId);
    }
}
