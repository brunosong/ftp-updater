package com.ftpupdater.api.upload.domain;

/**
 * 앱이 업체 FTP 서버에 직접 접속할 때 쓰는 정보.
 * 비밀번호가 들어 있어서 로그에 남기지 않습니다.
 */
public record FtpConnection(String host, int port, String username, String password) {

    /** 실수로 로그에 찍혀도 비밀번호가 드러나지 않게 */
    @Override
    public String toString() {
        return "FtpConnection[host=" + host + ", port=" + port + ", username=" + username + ", password=(숨김)]";
    }
}
