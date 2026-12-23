package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.common.request.UploadMode;
import com.ftpupdater.api.common.request.ClientVersionHeader;
import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.common.request.RequesterReader;
import com.ftpupdater.api.file.FilePathRules;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.FileRecordResponse;
import com.ftpupdater.api.upload.application.port.in.UploadFileUseCase;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;

/**
 * [입력 어댑터] 서버를 거쳐 올리기(중계) HTTP API. 로그인(토큰)이 필요합니다.
 *
 *   PUT /api/files?folderPath=&fileName=&mode=    요청 본문(body)이 파일 그 자체 (application/octet-stream)
 *
 * 트랜스코딩 접속이거나 저장소가 SFTP 일 때 씁니다. S3 로 바로 올리기는 DirectUploadController.
 */
@RestController
class RelayUploadController {

    private final UploadFileUseCase uploadFileUseCase;

    RelayUploadController(UploadFileUseCase uploadFileUseCase) {
        this.uploadFileUseCase = uploadFileUseCase;
    }

    /**
     * 파일을 받아 저장소에 저장합니다. 파일을 메모리에 다 올리지 않고, 받는 대로 저장소로 흘려보냅니다.
     * 같은 이름 파일이 있으면 덮어씁니다. 성공하면 남긴 기록(action: NEW 또는 OVERWRITE)을 돌려줍니다.
     */
    @PutMapping(value = "/api/files", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    FileRecordResponse upload(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam @Pattern(regexp = FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
            String folderPath,
            @RequestParam @Pattern(regexp = FilePathRules.FILE_NAME, message = FilePathRules.FILE_NAME_MESSAGE)
            String fileName,
            @RequestParam UploadMode mode,
            @RequestHeader(value = ClientVersionHeader.NAME, required = false) String clientVersion,
            HttpServletRequest httpRequest,
            InputStream content) {
        Requester requester = RequesterReader.read(jwt, clientVersion, httpRequest);
        FileRecord record = uploadFileUseCase.upload(requester, mode, folderPath, fileName, content);
        return FileRecordResponse.from(record);
    }
}
