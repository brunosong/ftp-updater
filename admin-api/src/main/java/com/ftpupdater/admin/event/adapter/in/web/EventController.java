package com.ftpupdater.admin.event.adapter.in.web;

import com.ftpupdater.admin.common.request.OperatorReader;
import com.ftpupdater.admin.event.application.port.in.BrowseEventUseCase;
import com.ftpupdater.admin.event.application.port.in.HandleUnsentEventUseCase;
import com.ftpupdater.admin.event.application.port.in.HandleUnsentEventUseCase.Handled;
import com.ftpupdater.admin.event.domain.SentEvent;
import com.ftpupdater.admin.event.domain.UnsentEvent;
import com.ftpupdater.admin.event.domain.UnsentKind;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * [입력 어댑터] 보낼 곳 하나의 이벤트 API. 관리자 토큰만 들어올 수 있습니다.
 * 앞에 모두 /api/admin/event-targets/{id} 가 붙습니다.
 *
 *   GET  /unsent?kind=WAITING&afterTime=&afterId=&size=   못 보낸 것 (kind 는 WAITING 또는 STOPPED)
 *   GET  /sent?beforeTime=&beforeId=&size=                보낸 것 (최근 것부터)
 *   POST /unsent/resend             고른 것 다시 보내기 {"eventIds":[1,2]}
 *   POST /unsent/resend-stopped     멈춘 것 모두 다시 보내기
 *   POST /unsent/discard            고른 것 버리기 {"eventIds":[1,2]}
 *   POST /unsent/discard-all        모두 버리기 {"kind":"STOPPED"}
 *        → {"count": 처리한 수, "hasMore": 더 남았는지}. 한 번에 10,000건까지라 hasMore 면 또 부릅니다.
 */
@RestController
@RequestMapping("/api/admin/event-targets/{targetId}")
class EventController {

    private final BrowseEventUseCase browse;
    private final HandleUnsentEventUseCase handle;

    EventController(BrowseEventUseCase browse, HandleUnsentEventUseCase handle) {
        this.browse = browse;
        this.handle = handle;
    }

    @GetMapping("/unsent")
    List<UnsentEvent> listUnsent(@PathVariable long targetId, @RequestParam UnsentKind kind,
                                 @RequestParam(required = false) Instant afterTime,
                                 @RequestParam(required = false) Long afterId,
                                 @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listUnsent(targetId, kind, afterTime, afterId, size);
    }

    @GetMapping("/sent")
    List<SentEvent> listSent(@PathVariable long targetId, @RequestParam(required = false) Instant beforeTime,
                             @RequestParam(required = false) Long beforeId,
                             @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listSent(targetId, beforeTime, beforeId, size);
    }

    @PostMapping("/unsent/resend")
    Handled resend(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long targetId,
                   @RequestBody @Valid EventRequests.EventIds request) {
        return handle.resend(OperatorReader.read(jwt, httpRequest), targetId, request.eventIds());
    }

    @PostMapping("/unsent/resend-stopped")
    Handled resendAllStopped(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long targetId) {
        return handle.resendAllStopped(OperatorReader.read(jwt, httpRequest), targetId);
    }

    @PostMapping("/unsent/discard")
    Handled discard(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long targetId,
                    @RequestBody @Valid EventRequests.EventIds request) {
        return handle.discard(OperatorReader.read(jwt, httpRequest), targetId, request.eventIds());
    }

    @PostMapping("/unsent/discard-all")
    Handled discardAll(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long targetId,
                       @RequestBody @Valid EventRequests.DiscardAll request) {
        return handle.discardAll(OperatorReader.read(jwt, httpRequest), targetId, request.kind());
    }
}
