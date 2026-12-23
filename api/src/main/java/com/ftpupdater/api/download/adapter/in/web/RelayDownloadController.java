package com.ftpupdater.api.download.adapter.in.web;

import com.ftpupdater.api.common.request.ClientVersionHeader;
import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.common.request.RequesterReader;
import com.ftpupdater.api.file.FilePathRules;
import com.ftpupdater.api.download.application.port.in.DownloadFileUseCase;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * [입력 어댑터] 서버를 거쳐 내려받기(중계) HTTP API. 로그인(토큰)이 필요합니다.
 *
 *   GET /api/files/content?folderPath=&fileName=    응답 본문(body)이 파일 그 자체
 *
 * 저장소가 SFTP 일 때 씁니다. S3 에서 바로 받기는 DirectDownloadController.
 */
@RestController
class RelayDownloadController {

    private final DownloadFileUseCase downloadFileUseCase;

    RelayDownloadController(DownloadFileUseCase downloadFileUseCase) {
        this.downloadFileUseCase = downloadFileUseCase;
    }

    /**
     * 파일 내용을 보냅니다. 저장소에서 읽는 대로 흘려보내서 큰 파일도 메모리에 다 올리지 않습니다.
     *
     * 보내기 전에 목록에 있는 파일인지 먼저 확인합니다.
     * (없으면 404 JSON 오류. 파일을 보내기 시작한 뒤에는 오류 JSON 을 보낼 수 없어서)
     */
    @GetMapping("/api/files/content")
    void download(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam @Pattern(regexp = FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
            String folderPath,
            @RequestParam @Pattern(regexp = FilePathRules.FILE_NAME, message = FilePathRules.FILE_NAME_MESSAGE)
            String fileName,
            @RequestHeader(value = ClientVersionHeader.NAME, required = false) String clientVersion,
            HttpServletRequest httpRequest,
            HttpServletResponse response) throws IOException {
        Requester requester = RequesterReader.read(jwt, clientVersion, httpRequest);
        downloadFileUseCase.findFile(requester, folderPath, fileName); // 권한이 없으면 여기서 403, 파일이 없으면 404

        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        downloadFileUseCase.download(requester, folderPath, fileName, response.getOutputStream());
    }
}
