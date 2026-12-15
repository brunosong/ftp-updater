package com.ftpupdater.api.upload.application.port.in;

/** 받은 파일 내용의 해시가 업로드 시작 때 알린 해시와 다를 때. (전송 중 깨졌거나, 다른 파일을 보냄) */
public class ContentMismatchException extends RuntimeException {

    public ContentMismatchException(String expectedHash, String actualHash) {
        super("받은 파일 내용이 업로드 시작 때 알린 파일과 다릅니다. (알린 해시 " + shorten(expectedHash)
                + "…, 받은 해시 " + shorten(actualHash) + "…)");
    }

    private static String shorten(String hash) {
        return hash.substring(0, 12);
    }
}
