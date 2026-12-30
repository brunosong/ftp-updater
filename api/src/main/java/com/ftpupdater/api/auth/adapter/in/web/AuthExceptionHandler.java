package com.ftpupdater.api.auth.adapter.in.web;

import com.ftpupdater.api.auth.application.port.in.IdpLoginFailedException;
import com.ftpupdater.api.auth.application.port.in.IdpUnavailableException;
import com.ftpupdater.api.auth.application.port.in.LoginFailedException;
import com.ftpupdater.api.common.web.ApiError;
import com.ftpupdater.api.user.IdpUserRejectedException;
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

    /** IdP 에서 받은 교환권이나 신분증이 맞지 않음 → 401 */
    @ExceptionHandler(IdpLoginFailedException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    ApiError handleIdpLoginFailed(IdpLoginFailedException e) {
        return new ApiError("LOGIN_FAILED", e.getMessage());
    }

    /** 신분은 확인됐지만 들어올 수 없는 사람 (비활성 계정 등) → 403 */
    @ExceptionHandler(IdpUserRejectedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    ApiError handleIdpUserRejected(IdpUserRejectedException e) {
        return new ApiError("LOGIN_REJECTED", e.getMessage());
    }

    /** IdP(로그인 서버)에 연결할 수 없음 → 503 */
    @ExceptionHandler(IdpUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    ApiError handleIdpUnavailable(IdpUnavailableException e) {
        return new ApiError("IDP_UNAVAILABLE", e.getMessage());
    }
}
