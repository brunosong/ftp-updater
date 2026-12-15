package com.ftpupdater.api.upload.application.port.out;

import java.util.Map;

/**
 * 클라이언트가 파일 내용을 "어디로 보내야 하는지".
 *
 * @param direct  true  = 저장소(S3 등)에 직접 보냄. url 은 몇 분만 쓸 수 있는 임시 업로드 주소(Presigned URL).
 *                       다 보내면 클라이언트가 서버에 "다 올렸어요"(complete)를 알려야 합니다.
 *                false = API 서버로 보냄. 서버가 받아서 저장소(SFTP)에 저장하고 바로 확인까지 합니다.
 * @param url     direct 일 때만: 임시 업로드 주소
 * @param headers direct 일 때만: 보낼 때 꼭 붙여야 하는 머리글 (예: 파일 해시, 파일 종류). 서명에 들어가 있어서 바꾸면 거부됩니다.
 */
public record UploadTarget(boolean direct, String url, Map<String, String> headers) {

    /** 저장소에 직접 보내는 경우 */
    public static UploadTarget direct(String url, Map<String, String> headers) {
        return new UploadTarget(true, url, headers);
    }

    /** API 서버를 거쳐서 보내는 경우 (주소는 입력 어댑터가 정함) */
    public static UploadTarget throughServer() {
        return new UploadTarget(false, null, Map.of());
    }
}
