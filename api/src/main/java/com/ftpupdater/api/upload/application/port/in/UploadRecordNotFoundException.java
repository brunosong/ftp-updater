package com.ftpupdater.api.upload.application.port.in;

/** 없는 업로드 기록 번호로 요청했을 때. */
public class UploadRecordNotFoundException extends RuntimeException {

    public UploadRecordNotFoundException(long uploadId) {
        super("업로드 기록을 찾을 수 없습니다. (번호: " + uploadId + ")");
    }
}
