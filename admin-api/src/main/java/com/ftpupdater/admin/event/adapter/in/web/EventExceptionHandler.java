package com.ftpupdater.admin.event.adapter.in.web;

import com.ftpupdater.admin.common.web.ApiError;
import com.ftpupdater.admin.event.application.port.in.EventTargetConflictException;
import com.ftpupdater.admin.event.application.port.in.EventTargetNotFoundException;
import com.ftpupdater.admin.event.application.port.in.InvalidEventTargetException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 이벤트 모듈의 오류 → HTTP 응답 변환.
 * 공통 처리기(CommonExceptionHandler)보다 먼저 실행되도록 순서를 앞으로 둡니다.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class EventExceptionHandler {

    @ExceptionHandler(EventTargetNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiError handleNotFound(EventTargetNotFoundException e) {
        return new ApiError("EVENT_TARGET_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(EventTargetConflictException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ApiError handleConflict(EventTargetConflictException e) {
        return new ApiError("EVENT_TARGET_CONFLICT", e.getMessage());
    }

    @ExceptionHandler(InvalidEventTargetException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ApiError handleInvalid(InvalidEventTargetException e) {
        return new ApiError("INVALID_EVENT_TARGET", e.getMessage());
    }
}
