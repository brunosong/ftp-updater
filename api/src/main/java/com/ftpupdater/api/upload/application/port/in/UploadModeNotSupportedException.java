package com.ftpupdater.api.upload.application.port.in;

/** 트랜스코딩 접속을 골랐는데 서버에 업체 FTP 가 설정되어 있지 않음 (app.ftp.enabled) */
public class UploadModeNotSupportedException extends RuntimeException {

    public UploadModeNotSupportedException() {
        super("이 서버에는 트랜스코딩 접속이 설정되어 있지 않습니다. 일반 접속으로 올리거나 관리자에게 문의하세요.");
    }
}
