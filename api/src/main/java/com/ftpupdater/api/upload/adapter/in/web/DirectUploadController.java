package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.record.FileRecordResponse;
import com.ftpupdater.api.upload.application.port.in.DirectUploadUseCase;
import com.ftpupdater.api.upload.application.port.in.Requester;
import com.ftpupdater.api.upload.application.port.in.StartedUpload;
import com.ftpupdater.api.record.FileRecord;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * [입력 어댑터] 직접 올리기 HTTP API (S3 허가증 주소). 모두 로그인(토큰)이 필요합니다.
 * 파일 내용은 이 서버로 오지 않습니다. 이 서버는 허락·확인·기록만 합니다.
 *
 *   POST /api/uploads                        올리기 시작. 본문 JSON (StartUploadRequest) → 허가증 주소
 *   (앱이 받은 주소로 저장소에 직접 PUT)
 *   POST /api/uploads/{uploadId}/complete    다 올렸음. 서버가 저장소에서 확인하고 기록 → 남긴 기록
 *
 * 저장소가 SFTP 이거나 올리기를 FTP 로 하는 설정이면 시작 응답이 direct: false 입니다. 그때 앱은 예전처럼 PUT /api/files 로 보냅니다.
 *
 * "누가"는 토큰(jwt)에서, "어디서"는 접속 IP에서 꺼냅니다. 클라이언트가 보낸 값을 믿지 않습니다.
 */
@RestController
class DirectUploadController {

    private final DirectUploadUseCase directUploadUseCase;

    DirectUploadController(DirectUploadUseCase directUploadUseCase) {
        this.directUploadUseCase = directUploadUseCase;
    }

    @PostMapping(value = "/api/uploads", consumes = MediaType.APPLICATION_JSON_VALUE)
    StartUploadResponse start(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody @Valid StartUploadRequest request,
            @RequestHeader(value = ClientVersionHeader.NAME, required = false) String clientVersion,
            HttpServletRequest httpRequest) {
        Requester requester = toRequester(jwt, clientVersion, httpRequest);
        StartedUpload started = directUploadUseCase.start(requester, request.folderPath(), request.fileName(),
                request.fileSize());
        return StartUploadResponse.from(started);
    }

    @PostMapping("/api/uploads/{uploadId}/complete")
    FileRecordResponse complete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String uploadId,
            @RequestHeader(value = ClientVersionHeader.NAME, required = false) String clientVersion,
            HttpServletRequest httpRequest) {
        Requester requester = toRequester(jwt, clientVersion, httpRequest);
        FileRecord record = directUploadUseCase.complete(requester, uploadId);
        return FileRecordResponse.from(record);
    }

    /** 요청한 사람: "누가"는 토큰에서, "어디서"는 접속 IP에서 꺼냅니다. (FileController 와 같음) */
    private static Requester toRequester(Jwt jwt, String clientVersion, HttpServletRequest httpRequest) {
        return new Requester(
                jwt.getSubject(),
                jwt.getClaimAsString("name"),
                httpRequest.getRemoteAddr(),
                ClientVersionHeader.shorten(clientVersion));
    }
}
