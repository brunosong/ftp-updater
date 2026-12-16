package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.common.web.ApiError;
import com.ftpupdater.api.upload.application.port.in.ContentMismatchException;
import com.ftpupdater.api.upload.application.port.in.StoredFileNotFoundException;
import com.ftpupdater.api.upload.application.port.in.SyncAlreadyRunningException;
import com.ftpupdater.api.upload.application.port.in.UploadRecordNotFoundException;
import com.ftpupdater.api.upload.application.port.in.UploadedFileNotFoundException;
import com.ftpupdater.api.upload.application.port.out.FileStorageException;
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

    /** 받은 파일 내용이 시작 때 알린 해시와 다름 → 기록은 이미 "실패"로 남음 */
    @ExceptionHandler(ContentMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ApiError handleContentMismatch(ContentMismatchException e) {
        return new ApiError("CONTENT_MISMATCH", e.getMessage());
    }

    /** "다 올렸어요" 했는데 저장소에 파일이 없음 → 기록은 이미 "실패"로 남음 */
    @ExceptionHandler(UploadedFileNotFoundException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ApiError handleUploadedFileNotFound(UploadedFileNotFoundException e) {
        return new ApiError("FILE_NOT_IN_STORAGE", e.getMessage());
    }

    /** 파일 저장소(SFTP, S3) 쪽 문제 → 502 (이 서버 뒤의 다른 서버가 실패). 업로드·삭제 기록은 이미 "실패"로 남음 */
    @ExceptionHandler(FileStorageException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    ApiError handleStorageError(FileStorageException e) {
        return new ApiError("STORAGE_ERROR", e.getMessage());
    }

    /** 내려받거나 지우려는 파일이 저장소에 없음 */
    @ExceptionHandler(StoredFileNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiError handleStoredFileNotFound(StoredFileNotFoundException e) {
        return new ApiError("FILE_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(SyncAlreadyRunningException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ApiError handleSyncRunning(SyncAlreadyRunningException e) {
        return new ApiError("SYNC_ALREADY_RUNNING", e.getMessage());
    }

    @ExceptionHandler(UploadAlreadyFinishedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ApiError handleAlreadyFinished(UploadAlreadyFinishedException e) {
        return new ApiError("UPLOAD_ALREADY_FINISHED", e.getMessage());
    }
}
