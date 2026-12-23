package com.ftpupdater.admin.permission.adapter.in.web;

import com.ftpupdater.admin.common.web.ApiError;
import com.ftpupdater.admin.permission.application.port.in.PermissionConflictException;
import com.ftpupdater.admin.permission.application.port.in.PermissionNotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 권한 모듈의 오류 → HTTP 응답 변환.
 * 공통 처리기(CommonExceptionHandler)보다 먼저 실행되도록 순서를 앞으로 둡니다.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class PermissionExceptionHandler {

    @ExceptionHandler(PermissionNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiError handleNotFound(PermissionNotFoundException e) {
        return new ApiError("PERMISSION_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(PermissionConflictException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ApiError handleConflict(PermissionConflictException e) {
        return new ApiError("PERMISSION_CONFLICT", e.getMessage());
    }
}
