package com.ftpupdater.api.scan.adapter.in.web;

import com.ftpupdater.api.common.web.ApiError;
import com.ftpupdater.api.scan.application.port.in.StorageScanAlreadyRunningException;
import com.ftpupdater.api.scan.application.port.in.StorageScanNotFoundException;
import com.ftpupdater.api.scan.application.port.in.StorageScanNotSupportedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 저장소 점검 모듈의 오류 → HTTP 응답 변환. (저장소 오류는 file 모듈의 FileExceptionHandler)
 * 공통 처리기(CommonExceptionHandler)보다 먼저 실행되도록 순서를 앞으로 둡니다.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class StorageScanExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(StorageScanExceptionHandler.class);

    /** 이 저장소·DB 에서는 할 수 없음 (예: SFTP) */
    @ExceptionHandler(StorageScanNotSupportedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ApiError handleStorageScanNotSupported(StorageScanNotSupportedException e) {
        log.info("저장소 점검 불가: {}", e.getMessage());
        return new ApiError("STORAGE_SCAN_NOT_SUPPORTED", e.getMessage());
    }

    /** 끝나지 않은 작업이 이미 있음 */
    @ExceptionHandler(StorageScanAlreadyRunningException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ApiError handleStorageScanAlreadyRunning(StorageScanAlreadyRunningException e) {
        log.info("저장소 점검 중복 시작 요청");
        return new ApiError("STORAGE_SCAN_ALREADY_RUNNING", e.getMessage());
    }

    /** 없는 작업 번호 */
    @ExceptionHandler(StorageScanNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiError handleStorageScanNotFound(StorageScanNotFoundException e) {
        return new ApiError("STORAGE_SCAN_NOT_FOUND", e.getMessage());
    }
}
