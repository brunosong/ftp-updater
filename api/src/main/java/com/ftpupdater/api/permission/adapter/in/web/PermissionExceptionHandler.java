package com.ftpupdater.api.permission.adapter.in.web;

import com.ftpupdater.api.common.web.ApiError;
import com.ftpupdater.api.permission.FolderAccessDeniedException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 폴더 권한 없음 → 403. 올리기·내려받기 등 모든 모듈의 요청에 적용됩니다.
 * 공통 처리기(CommonExceptionHandler)보다 먼저 실행되도록 순서를 앞으로 둡니다.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class PermissionExceptionHandler {

    @ExceptionHandler(FolderAccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    ApiError handleAccessDenied(FolderAccessDeniedException e) {
        return new ApiError("FOLDER_ACCESS_DENIED", e.getMessage());
    }
}
