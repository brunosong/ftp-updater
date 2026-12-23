package com.ftpupdater.api.file.adapter.in.web;

import com.ftpupdater.api.common.web.ApiError;
import com.ftpupdater.api.file.FileStorageException;
import com.ftpupdater.api.file.StorageBusyException;
import com.ftpupdater.api.file.StoredFileNotFoundException;
import com.ftpupdater.api.file.application.port.in.InvalidMoveException;
import com.ftpupdater.api.file.application.port.in.MoveTargetExistsException;
import com.ftpupdater.api.file.application.port.in.StoredFolderNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 파일 모듈의 오류 → HTTP 응답 변환. (없는 파일, 옮길 수 없음, 저장소 오류)
 * 올리기·내려받기 중에 난 저장소 오류도 여기서 바꿉니다. 오류 처리기는 모든 모듈의 요청에 적용되기 때문입니다.
 * 공통 처리기(CommonExceptionHandler)보다 먼저 실행되도록 순서를 앞으로 둡니다.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class FileExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(FileExceptionHandler.class);

    /** 내려받거나 지우려는 파일이 목록에 없음 */
    @ExceptionHandler(StoredFileNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiError handleStoredFileNotFound(StoredFileNotFoundException e) {
        log.info("없는 파일 요청: {}", e.getMessage());
        return new ApiError("FILE_NOT_FOUND", e.getMessage());
    }

    /** 옮기려는 폴더가 목록에 없음 */
    @ExceptionHandler(StoredFolderNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiError handleStoredFolderNotFound(StoredFolderNotFoundException e) {
        log.info("없는 폴더 요청: {}", e.getMessage());
        return new ApiError("FOLDER_NOT_FOUND", e.getMessage());
    }

    /** 옮길 수 없는 요청 (맨 위 폴더, 이미 그 폴더에 있음, 자기 안으로) → 400 */
    @ExceptionHandler(InvalidMoveException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ApiError handleInvalidMove(InvalidMoveException e) {
        return new ApiError("INVALID_MOVE", e.getMessage());
    }

    /** 옮길 곳에 같은 이름이 있음 → 409 (덮어쓰지 않음) */
    @ExceptionHandler(MoveTargetExistsException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ApiError handleMoveTargetExists(MoveTargetExistsException e) {
        return new ApiError("ALREADY_EXISTS", e.getMessage());
    }

    /** 저장소 접속을 모두 다른 작업이 쓰는 중 → 503 (잠시 후 다시). 목록과 기록은 바뀌지 않음 */
    @ExceptionHandler(StorageBusyException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    ApiError handleStorageBusy(StorageBusyException e) {
        return new ApiError("STORAGE_BUSY", e.getMessage());
    }

    /** 파일 저장소(SFTP, S3) 쪽 문제 → 502 (이 서버 뒤의 다른 서버가 실패). 목록과 기록은 바뀌지 않음 */
    @ExceptionHandler(FileStorageException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    ApiError handleStorageError(FileStorageException e) {
        return new ApiError("STORAGE_ERROR", e.getMessage());
    }
}
