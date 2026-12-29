package com.ftpupdater.api.event.adapter.in.web;

import com.ftpupdater.api.common.request.RequesterReader;
import com.ftpupdater.api.common.web.ApiError;
import com.ftpupdater.api.event.application.port.in.EventTargetNotFoundException;
import com.ftpupdater.api.event.application.port.in.TestEventTargetUseCase;
import com.ftpupdater.api.event.domain.SendResult;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * [입력 어댑터] 관리자 페이지의 [시험 보내기]. 관리자만 부를 수 있습니다. (SecurityConfig 가 /api/admin/** 을 막음)
 * 보낼 곳을 정하는 일은 관리자 서버(admin-api)가 하지만, 실제로 보내는 코드가 여기 있어서 시험도 여기서 합니다.
 *
 *   POST /api/admin/event-target-tests/{targetId}
 *     → {"succeeded": true, "httpStatus": 200, "error": null}. 받는 쪽이 실패로 답해도 200 과 이 결과. 10초까지 기다림
 */
@RestController
class EventTestController {

    private final TestEventTargetUseCase testEventTargetUseCase;

    EventTestController(TestEventTargetUseCase testEventTargetUseCase) {
        this.testEventTargetUseCase = testEventTargetUseCase;
    }

    @PostMapping("/api/admin/event-target-tests/{targetId}")
    TestResponse sendTest(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest,
                          @PathVariable long targetId) throws InterruptedException {
        SendResult result = testEventTargetUseCase.sendTest(RequesterReader.read(jwt, null, httpRequest), targetId);
        return new TestResponse(result.succeeded(), result.httpStatus(), result.error());
    }

    @ExceptionHandler(EventTargetNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiError handleNotFound(EventTargetNotFoundException e) {
        return new ApiError("EVENT_TARGET_NOT_FOUND", e.getMessage());
    }

    record TestResponse(boolean succeeded, Integer httpStatus, String error) {
    }
}
