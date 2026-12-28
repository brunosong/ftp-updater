package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.common.request.ClientVersionHeader;
import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.common.request.RequesterReader;
import com.ftpupdater.api.record.FileRecordResponse;
import com.ftpupdater.api.upload.application.port.in.FtpDirectUploadUseCase;
import com.ftpupdater.api.upload.application.port.in.StartedFtpUpload;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * [입력 어댑터] 트랜스코딩 파일을 앱이 업체 FTP 로 직접 올리기 HTTP API. 모두 로그인(토큰)이 필요합니다.
 * 파일 내용은 이 서버로 오지 않습니다.
 *
 *   GET  /api/ftp-connection                   로그인한 뒤 한 번. FTP 접속 정보
 *   POST /api/ftp-uploads                      올리기 시작. 본문 JSON (StartFtpUploadRequest)
 *   (앱이 업체 FTP 로 직접 올림)
 *   POST /api/ftp-uploads/{uploadId}/complete  다 올렸음. 서버가 저장소에서 확인하고 기록 → 남긴 기록
 */
@RestController
class FtpDirectUploadController {

    private final FtpDirectUploadUseCase ftpDirectUploadUseCase;

    FtpDirectUploadController(FtpDirectUploadUseCase ftpDirectUploadUseCase) {
        this.ftpDirectUploadUseCase = ftpDirectUploadUseCase;
    }

    @GetMapping("/api/ftp-connection")
    FtpConnectionResponse connection(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(value = ClientVersionHeader.NAME, required = false) String clientVersion,
            HttpServletRequest httpRequest) {
        Requester requester = RequesterReader.read(jwt, clientVersion, httpRequest);
        return FtpConnectionResponse.from(ftpDirectUploadUseCase.findConnection(requester));
    }

    @PostMapping(value = "/api/ftp-uploads", consumes = MediaType.APPLICATION_JSON_VALUE)
    StartedFtpUpload start(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody @Valid StartFtpUploadRequest request,
            @RequestHeader(value = ClientVersionHeader.NAME, required = false) String clientVersion,
            HttpServletRequest httpRequest) {
        Requester requester = RequesterReader.read(jwt, clientVersion, httpRequest);
        return ftpDirectUploadUseCase.start(requester, request.folderPath(), request.fileName(), request.fileSize());
    }

    @PostMapping("/api/ftp-uploads/{uploadId}/complete")
    FileRecordResponse complete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String uploadId,
            @RequestHeader(value = ClientVersionHeader.NAME, required = false) String clientVersion,
            HttpServletRequest httpRequest) {
        Requester requester = RequesterReader.read(jwt, clientVersion, httpRequest);
        return FileRecordResponse.from(ftpDirectUploadUseCase.complete(requester, uploadId));
    }
}
