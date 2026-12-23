package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.common.web.ApiError;
import com.ftpupdater.api.upload.application.port.in.FileTooLargeException;
import com.ftpupdater.api.upload.application.port.in.StorageScanAlreadyRunningException;
import com.ftpupdater.api.upload.application.port.in.StorageScanNotFoundException;
import com.ftpupdater.api.upload.application.port.in.StorageScanNotSupportedException;
import com.ftpupdater.api.upload.application.port.in.UploadNotFoundException;
import com.ftpupdater.api.upload.application.port.in.UploadNotReceivedException;
import com.ftpupdater.api.upload.application.port.in.UploadNotYoursException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 업로드 모듈의 오류 → HTTP 응답 변환. (없는 파일, 저장소 오류는 file 모듈의 FileExceptionHandler)
 * 공통 처리기(CommonExceptionHandler)보다 먼저 실행되도록 순서를 앞으로 둡니다.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class UploadExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(UploadExceptionHandler.class);

    // ───────── 직접 올리기 (S3) ─────────

    /** 완료하려는 올리기 요청이 없음 (이미 완료, 기한 지남, 번호 틀림) → 404 */
    @ExceptionHandler(UploadNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiError handleUploadNotFound(UploadNotFoundException e) {
        log.info("없는 올리기 완료 요청: {}", e.getMessage());
        return new ApiError("UPLOAD_NOT_FOUND", e.getMessage());
    }

    /** 다른 사람이 시작한 올리기를 완료하려 함 → 403 */
    @ExceptionHandler(UploadNotYoursException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    ApiError handleUploadNotYours(UploadNotYoursException e) {
        return new ApiError("UPLOAD_NOT_YOURS", e.getMessage());
    }

    /** 저장소에 아직 안 올라왔거나 크기가 다름 → 409. 목록과 기록은 바뀌지 않음 */
    @ExceptionHandler(UploadNotReceivedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ApiError handleUploadNotReceived(UploadNotReceivedException e) {
        return new ApiError("UPLOAD_NOT_RECEIVED", e.getMessage());
    }

    /** 한 번에 올릴 수 있는 크기보다 큼 → 413 */
    @ExceptionHandler(FileTooLargeException.class)
    @ResponseStatus(HttpStatus.CONTENT_TOO_LARGE)
    ApiError handleFileTooLarge(FileTooLargeException e) {
        return new ApiError("FILE_TOO_LARGE", e.getMessage());
    }

    /** 저장소 점검: 이 저장소·DB 에서는 할 수 없음 (예: SFTP) */
    @ExceptionHandler(StorageScanNotSupportedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ApiError handleStorageScanNotSupported(StorageScanNotSupportedException e) {
        log.info("저장소 점검 불가: {}", e.getMessage());
        return new ApiError("STORAGE_SCAN_NOT_SUPPORTED", e.getMessage());
    }

    /** 저장소 점검: 끝나지 않은 작업이 이미 있음 */
    @ExceptionHandler(StorageScanAlreadyRunningException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ApiError handleStorageScanAlreadyRunning(StorageScanAlreadyRunningException e) {
        log.info("저장소 점검 중복 시작 요청");
        return new ApiError("STORAGE_SCAN_ALREADY_RUNNING", e.getMessage());
    }

    /** 저장소 점검: 없는 작업 번호 */
    @ExceptionHandler(StorageScanNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiError handleStorageScanNotFound(StorageScanNotFoundException e) {
        return new ApiError("STORAGE_SCAN_NOT_FOUND", e.getMessage());
    }
}
