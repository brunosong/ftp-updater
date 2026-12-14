package com.ftpupdater.api.auth.adapter.in.web;

import com.ftpupdater.api.auth.application.port.in.LoginFailedException;
import com.ftpupdater.api.common.web.ApiError;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 인증 모듈의 오류 → HTTP 응답 변환.
 * 공통 처리기(CommonExceptionHandler)보다 먼저 실행되도록 순서를 앞으로 둡니다.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class AuthExceptionHandler {

    @ExceptionHandler(LoginFailedException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    ApiError handleLoginFailed(LoginFailedException e) {
        return new ApiError("LOGIN_FAILED", e.getMessage());
    }
}
