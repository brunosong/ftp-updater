package com.ftpupdater.api.upload.domain;

/** 다른 사람이 시작한 업로드 기록을 끝내려고 할 때. */
public class NotUploadOwnerException extends RuntimeException {

    public NotUploadOwnerException() {
        super("본인이 시작한 업로드만 완료하거나 실패로 기록할 수 있습니다.");
    }
}
