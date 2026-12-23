package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.common.request.UploadMode;
import com.ftpupdater.api.upload.application.port.in.ListUploadModesUseCase;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * [입력 어댑터] 고를 수 있는 접속. 로그인(토큰)이 필요합니다.
 *
 *   GET /api/upload-modes  → ["NORMAL", "TRANSCODING"] 중 이 사람에게 허용된 것
 */
@RestController
class UploadModeController {

    private final ListUploadModesUseCase listUploadModesUseCase;

    UploadModeController(ListUploadModesUseCase listUploadModesUseCase) {
        this.listUploadModesUseCase = listUploadModesUseCase;
    }

    @GetMapping("/api/upload-modes")
    List<UploadMode> listUploadModes(@AuthenticationPrincipal Jwt jwt) {
        return listUploadModesUseCase.listFor(jwt.getSubject());
    }
}
