package com.ftpupdater.api.common.request;

/**
 * 클라이언트 프로그램 버전을 알려주는 HTTP 헤더. 기록의 "어떻게(어떤 버전으로)"에 남깁니다.
 */
public final class ClientVersionHeader {

    public static final String NAME = "X-Client-Version";

    private static final int MAX_LENGTH = 50;

    private ClientVersionHeader() {
    }

    /** 비었으면 null, 너무 길면 50자까지만 */
    static String shorten(String clientVersion) {
        if (clientVersion == null || clientVersion.isBlank()) {
            return null;
        }
        if (clientVersion.length() > MAX_LENGTH) {
            return clientVersion.substring(0, MAX_LENGTH);
        }
        return clientVersion;
    }
}
