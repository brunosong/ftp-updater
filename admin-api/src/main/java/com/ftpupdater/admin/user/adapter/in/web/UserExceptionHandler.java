package com.ftpupdater.admin.user.adapter.in.web;

import com.ftpupdater.admin.common.web.ApiError;
import com.ftpupdater.admin.user.application.port.in.CannotDisableSelfException;
import com.ftpupdater.admin.user.application.port.in.CannotRevokeSelfException;
import com.ftpupdater.admin.user.application.port.in.UserNotFoundException;
import com.ftpupdater.admin.user.application.port.in.UsernameTakenException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 사용자 모듈의 오류 → HTTP 응답 변환.
 * 공통 처리기(CommonExceptionHandler)보다 먼저 실행되도록 순서를 앞으로 둡니다.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class UserExceptionHandler {

    @ExceptionHandler(UserNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiError handleUserNotFound(UserNotFoundException e) {
        return new ApiError("USER_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(UsernameTakenException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ApiError handleUsernameTaken(UsernameTakenException e) {
        return new ApiError("USERNAME_TAKEN", e.getMessage());
    }

    @ExceptionHandler(CannotDisableSelfException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ApiError handleCannotDisableSelf(CannotDisableSelfException e) {
        return new ApiError("CANNOT_DISABLE_SELF", e.getMessage());
    }

    @ExceptionHandler(CannotRevokeSelfException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ApiError handleCannotRevokeSelf(CannotRevokeSelfException e) {
        return new ApiError("CANNOT_REVOKE_SELF", e.getMessage());
    }
}
