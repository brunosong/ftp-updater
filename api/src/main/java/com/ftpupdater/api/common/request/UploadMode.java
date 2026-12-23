package com.ftpupdater.api.common.request;

/**
 * 사용자가 고른 접속(올리는 길). 어느 쪽이든 파일은 같은 저장 공간에 들어갑니다.
 */
public enum UploadMode {

    /** 일반: 저장소로 바로 올림. 동영상이 변환되지 않음 */
    NORMAL("일반"),

    /** 트랜스코딩: 업체 FTP 로 올림. 업체가 동영상을 변환해 줌 */
    TRANSCODING("트랜스코딩");

    private final String text;

    UploadMode(String text) {
        this.text = text;
    }

    /** 메시지에 쓰는 한국어 이름 */
    public String text() {
        return text;
    }
}
