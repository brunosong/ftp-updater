package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.domain.FtpConnection;

import java.util.Optional;

/**
 * 업체 FTP 접속 정보 (GET /api/ftp-connection 의 응답 JSON). 비밀번호가 들어 있습니다.
 *
 * @param available false 면 앱이 FTP 로 직접 올리지 않습니다. 트랜스코딩 파일은 예전처럼 서버로 보내세요. (나머지 칸은 비어 있음)
 */
record FtpConnectionResponse(boolean available, String host, int port, String username, String password) {

    static FtpConnectionResponse from(Optional<FtpConnection> connection) {
        if (connection.isEmpty()) {
            return new FtpConnectionResponse(false, null, 0, null, null);
        }
        FtpConnection ftp = connection.get();
        return new FtpConnectionResponse(true, ftp.host(), ftp.port(), ftp.username(), ftp.password());
    }

    /** 실수로 로그에 찍혀도 비밀번호가 드러나지 않게 */
    @Override
    public String toString() {
        return "FtpConnectionResponse[available=" + available + ", password=(숨김)]";
    }
}
