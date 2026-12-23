package com.ftpupdater.api.record.adapter.in.web;

import com.ftpupdater.api.common.web.ApiError;
import com.ftpupdater.api.record.application.port.in.InvalidRecordSearchException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 기록 모듈의 오류 → HTTP 응답 변환.
 * 공통 처리기(CommonExceptionHandler)보다 먼저 실행되도록 순서를 앞으로 둡니다.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class RecordExceptionHandler {

    /** 기록 검색 조건이 잘못됨 (기간이 없거나 한 달보다 긺) → 400 */
    @ExceptionHandler(InvalidRecordSearchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ApiError handleInvalidRecordSearch(InvalidRecordSearchException e) {
        return new ApiError("INVALID_RECORD_SEARCH", e.getMessage());
    }
}
