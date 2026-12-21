package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.application.port.in.DownloadFileUseCase;
import com.ftpupdater.api.upload.application.port.in.Requester;
import com.ftpupdater.api.upload.application.port.in.StartedDownload;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * [입력 어댑터] 직접 내려받기 HTTP API (S3 허가증 주소). 로그인(토큰)이 필요합니다.
 * 파일 내용은 이 서버를 지나가지 않습니다. 이 서버는 허락·기록만 합니다.
 *
 *   POST /api/downloads    내려받기 시작. 본문 JSON (StartDownloadRequest) → 허가증 주소. 이때 기록을 남김
 *   (앱이 받은 주소로 저장소에서 직접 GET)
 *
 * 저장소가 SFTP 이면 응답이 direct: false 입니다. 그때 앱은 예전처럼 GET /api/files/content 로 받습니다.
 * "누가"는 토큰(jwt)에서, "어디서"는 접속 IP에서 꺼냅니다. 클라이언트가 보낸 값을 믿지 않습니다.
 */
@RestController
class DirectDownloadController {

    private final DownloadFileUseCase downloadFileUseCase;

    DirectDownloadController(DownloadFileUseCase downloadFileUseCase) {
        this.downloadFileUseCase = downloadFileUseCase;
    }

    @PostMapping(value = "/api/downloads", consumes = MediaType.APPLICATION_JSON_VALUE)
    StartDownloadResponse start(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody @Valid StartDownloadRequest request,
            @RequestHeader(value = ClientVersionHeader.NAME, required = false) String clientVersion,
            HttpServletRequest httpRequest) {
        Requester requester = new Requester(
                jwt.getSubject(),               // 누가: 토큰의 아이디
                jwt.getClaimAsString("name"),   // 누가: 토큰의 이름
                httpRequest.getRemoteAddr(),    // 어디서: 접속 IP
                ClientVersionHeader.shorten(clientVersion));
        StartedDownload started = downloadFileUseCase.startDirect(requester, request.folderPath(), request.fileName());
        return StartDownloadResponse.from(started);
    }
}
