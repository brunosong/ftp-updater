package com.ftpupdater.api.upload.application.port.in;

/** 다른 사람이 시작한 올리기를 완료하려고 할 때. (기록의 "누가"가 바뀌지 않게 막음) */
public class UploadNotYoursException extends RuntimeException {

    public UploadNotYoursException(String uploadId) {
        super("다른 사람이 시작한 올리기는 완료할 수 없습니다: " + uploadId);
    }
}
