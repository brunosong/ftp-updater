package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.common.web.ApiError;
import com.ftpupdater.api.upload.application.port.in.UploadRecordNotFoundException;
import com.ftpupdater.api.upload.domain.NotUploadOwnerException;
import com.ftpupdater.api.upload.domain.UploadAlreadyFinishedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 업로드 기록 모듈의 오류 → HTTP 응답 변환.
 * 공통 처리기(CommonExceptionHandler)보다 먼저 실행되도록 순서를 앞으로 둡니다.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class UploadExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(UploadExceptionHandler.class);

    @ExceptionHandler(UploadRecordNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiError handleNotFound(UploadRecordNotFoundException e) {
        return new ApiError("UPLOAD_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(NotUploadOwnerException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    ApiError handleNotOwner(NotUploadOwnerException e) {
        log.warn("다른 사람의 업로드 기록을 바꾸려는 요청: {}", e.getMessage());
        return new ApiError("NOT_UPLOAD_OWNER", e.getMessage());
    }

    @ExceptionHandler(UploadAlreadyFinishedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ApiError handleAlreadyFinished(UploadAlreadyFinishedException e) {
        return new ApiError("UPLOAD_ALREADY_FINISHED", e.getMessage());
    }
}
