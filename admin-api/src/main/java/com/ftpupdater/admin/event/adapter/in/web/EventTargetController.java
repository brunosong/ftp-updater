package com.ftpupdater.admin.event.adapter.in.web;

import com.ftpupdater.admin.common.request.OperatorReader;
import com.ftpupdater.admin.event.application.port.in.BrowseEventUseCase;
import com.ftpupdater.admin.event.application.port.in.ManageEventTargetUseCase;
import com.ftpupdater.admin.event.domain.EventCounts;
import com.ftpupdater.admin.event.domain.EventTarget;
import com.ftpupdater.admin.event.domain.EventTargetChange;
import com.ftpupdater.admin.event.domain.EventTargetSummary;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * [입력 어댑터] 이벤트를 보낼 곳 API. 관리자 토큰만 들어올 수 있습니다. (SecurityConfig 가 모든 주소를 막음)
 * 비밀 헤더의 값은 어떤 응답에도 들어 있지 않습니다. (value 가 null)
 *
 *   GET  /api/admin/event-targets?afterName=&size=       보낼 곳 목록 (이름순, 못 보낸 수 포함)
 *   GET  /api/admin/event-targets/{id}                   하나 (설정, 헤더)
 *   GET  /api/admin/event-targets/{id}/counts            못 보낸 수 (1,000까지만 셈)
 *   POST /api/admin/event-targets                        만들기 {설정}. 꺼진 채로 만들어짐
 *   POST /api/admin/event-targets/{id}/update            바꾸기 {"settings": {설정}, "updatedAt"}
 *   POST /api/admin/event-targets/{id}/enable, /disable  켜기, 끄기
 *   GET  /api/admin/event-target-changes?targetId=&beforeId=&size=   변경 기록
 *
 * 시험 보내기(/api/admin/event-target-tests)는 실제로 보내는 코드가 있는 api 서버에 있습니다.
 */
@RestController
class EventTargetController {

    private static final String TARGETS = "/api/admin/event-targets";

    private final BrowseEventUseCase browse;
    private final ManageEventTargetUseCase manage;

    EventTargetController(BrowseEventUseCase browse, ManageEventTargetUseCase manage) {
        this.browse = browse;
        this.manage = manage;
    }

    @GetMapping(TARGETS)
    List<EventTargetSummary> listTargets(@RequestParam(required = false) String afterName,
                                         @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listTargets(afterName, size);
    }

    @GetMapping(TARGETS + "/{targetId}")
    EventTarget getTarget(@PathVariable long targetId) {
        return browse.getTarget(targetId);
    }

    @GetMapping(TARGETS + "/{targetId}/counts")
    EventCounts countUnsent(@PathVariable long targetId) {
        return browse.countUnsent(targetId);
    }

    @PostMapping(TARGETS)
    @ResponseStatus(HttpStatus.CREATED)
    EventTarget create(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest,
                       @RequestBody @Valid EventRequests.Settings request) {
        return manage.create(OperatorReader.read(jwt, httpRequest), request.toSettings());
    }

    @PostMapping(TARGETS + "/{targetId}/update")
    EventTarget update(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest,
                       @PathVariable long targetId, @RequestBody @Valid EventRequests.Update request) {
        return manage.update(OperatorReader.read(jwt, httpRequest), targetId, request.settings().toSettings(), request.updatedAt());
    }

    @PostMapping(TARGETS + "/{targetId}/enable")
    EventTarget enable(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long targetId) {
        return manage.changeEnabled(OperatorReader.read(jwt, httpRequest), targetId, true);
    }

    @PostMapping(TARGETS + "/{targetId}/disable")
    EventTarget disable(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long targetId) {
        return manage.changeEnabled(OperatorReader.read(jwt, httpRequest), targetId, false);
    }

    @GetMapping("/api/admin/event-target-changes")
    List<EventTargetChange> listChanges(@RequestParam(required = false) Long targetId,
                                        @RequestParam(required = false) Long beforeId,
                                        @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listChanges(targetId, beforeId, size);
    }
}
