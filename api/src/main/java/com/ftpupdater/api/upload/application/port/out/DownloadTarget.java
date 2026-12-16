package com.ftpupdater.api.upload.application.port.out;

/**
 * 클라이언트가 파일 내용을 "어디서 받아야 하는지". (UploadTarget 의 내려받기 버전)
 *
 * @param direct true  = 저장소(S3 등)에서 직접 받음. url 은 몇 분만 쓸 수 있는 임시 내려받기 주소(Presigned URL).
 *               false = API 서버에서 받음. 서버가 저장소(SFTP)에서 읽어서 그대로 흘려보냅니다.
 * @param url    direct 일 때만: 임시 내려받기 주소
 */
public record DownloadTarget(boolean direct, String url) {

    /** 저장소에서 직접 받는 경우 */
    public static DownloadTarget direct(String url) {
        return new DownloadTarget(true, url);
    }

    /** API 서버를 거쳐서 받는 경우 (주소는 입력 어댑터가 정함) */
    public static DownloadTarget throughServer() {
        return new DownloadTarget(false, null);
    }
}
