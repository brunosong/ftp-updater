package com.ftpupdater.api.upload.application.port.in;

/** 기록 검색 조건이 잘못됨 (기간이 없음, 한 달보다 긺, 시작이 끝보다 늦음) */
public class InvalidRecordSearchException extends RuntimeException {

    public InvalidRecordSearchException(String message) {
        super(message);
    }
}
