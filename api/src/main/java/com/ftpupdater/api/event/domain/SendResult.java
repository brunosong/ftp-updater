package com.ftpupdater.api.event.domain;

/**
 * 한 번 보내 본 결과.
 *
 * @param httpStatus 받는 쪽의 답 (200, 500 …). 답을 못 받았으면 null
 * @param error      실패한 이유. 성공이면 null
 */
public record SendResult(Integer httpStatus, String error) {

    public static SendResult answered(int httpStatus) {
        if (httpStatus >= 200 && httpStatus < 300) {
            return new SendResult(httpStatus, null);
        }
        return new SendResult(httpStatus, "받는 쪽이 " + httpStatus + " 로 답함");
    }

    public static SendResult failed(String error) {
        return new SendResult(null, error);
    }

    public boolean succeeded() {
        return error == null;
    }
}
