package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.common.web.ApiError;
import com.ftpupdater.api.upload.application.port.in.StoredFileNotFoundException;
import com.ftpupdater.api.upload.application.port.out.FileStorageException;
import com.ftpupdater.api.upload.application.port.out.StorageBusyException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 업로드 모듈의 오류 → HTTP 응답 변환.
 * 공통 처리기(CommonExceptionHandler)보다 먼저 실행되도록 순서를 앞으로 둡니다.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class UploadExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(UploadExceptionHandler.class);

    /** 내려받거나 지우려는 파일이 목록에 없음 */
    @ExceptionHandler(StoredFileNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiError handleStoredFileNotFound(StoredFileNotFoundException e) {
        log.info("없는 파일 요청: {}", e.getMessage());
        return new ApiError("FILE_NOT_FOUND", e.getMessage());
    }

    /** 저장소 접속을 모두 다른 작업이 쓰는 중 → 503 (잠시 후 다시). 목록과 기록은 바뀌지 않음 */
    @ExceptionHandler(StorageBusyException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    ApiError handleStorageBusy(StorageBusyException e) {
        return new ApiError("STORAGE_BUSY", e.getMessage());
    }

    /** 파일 저장소(SFTP) 쪽 문제 → 502 (이 서버 뒤의 다른 서버가 실패). 목록과 기록은 바뀌지 않음 */
    @ExceptionHandler(FileStorageException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    ApiError handleStorageError(FileStorageException e) {
        return new ApiError("STORAGE_ERROR", e.getMessage());
    }
}
