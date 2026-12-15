package com.ftpupdater.api.upload.domain;

/** 이미 끝난(완료/실패) 업로드 기록을 다시 바꾸려고 할 때. */
public class UploadAlreadyFinishedException extends RuntimeException {

    public UploadAlreadyFinishedException(UploadStatus currentStatus) {
        super("이미 끝난 업로드입니다. (현재 상태: " + currentStatus + ")");
    }
}
