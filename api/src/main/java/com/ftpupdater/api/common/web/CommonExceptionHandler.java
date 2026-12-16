package com.ftpupdater.api.common.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 모든 모듈에 공통으로 적용되는 오류 처리.
 * 각 모듈만의 오류(예: 로그인 실패)는 그 모듈 안의 ExceptionHandler 에서 처리합니다.
 *
 * 순서를 가장 마지막(LOWEST_PRECEDENCE)으로 둬서, 모듈별 처리기가 먼저 기회를 갖게 합니다.
 */
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class CommonExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(CommonExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("요청 값이 올바르지 않습니다.");
        log.info("잘못된 요청 값: {}", message);
        return new ApiError("INVALID_REQUEST", message);
    }

    /** 주소에 붙은 값(?folderPath=...)이 검사 규칙(@Pattern 등)에 맞지 않을 때 */
    @ExceptionHandler(HandlerMethodValidationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleParameterValidation(HandlerMethodValidationException e) {
        String message = "요청 값이 올바르지 않습니다.";
        if (!e.getAllErrors().isEmpty()) {
            message = e.getAllErrors().get(0).getDefaultMessage();
        }
        log.info("잘못된 요청 값: {}", message);
        return new ApiError("INVALID_REQUEST", message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleUnreadable(HttpMessageNotReadableException e) {
        log.info("읽을 수 없는 요청 본문: {}", e.getMessage());
        return new ApiError("INVALID_REQUEST", "요청 형식이 올바르지 않습니다.");
    }

    /** 주소에 붙은 값의 모양이 틀렸을 때 (예: 날짜 자리에 from=abc, 번호 자리에 글자) */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        log.info("잘못된 요청 값: {}={}", e.getName(), e.getValue());
        return new ApiError("INVALID_REQUEST", "요청 값이 올바르지 않습니다. (" + e.getName() + ")");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleOthers(Exception e) {
        // 스프링이 이미 상태 코드를 정해둔 오류 (없는 주소 404, 허용되지 않는 메서드 405 등)
        if (e instanceof ErrorResponse errorResponse) {
            var status = errorResponse.getStatusCode();
            log.info("요청 오류 {}: {}", status.value(), e.getMessage());
            return ResponseEntity.status(status)
                    .body(new ApiError("HTTP_" + status.value(), "요청을 처리할 수 없습니다. (" + status.value() + ")"));
        }

        // 예상하지 못한 오류: 자세한 내용은 서버 로그에만 남기고, 클라이언트에는 간단히 알립니다.
        log.error("처리하지 못한 오류", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError("INTERNAL_ERROR", "서버 오류가 발생했습니다. 잠시 후 다시 시도하세요."));
    }
}
