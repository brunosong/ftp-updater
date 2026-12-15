package com.ftpupdater.api.upload.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 업로드 실패 알림 (클라이언트가 보내는 것). */
record FailUploadRequest(

        @NotBlank(message = "실패 이유를 입력하세요.")
        @Size(max = 500, message = "실패 이유는 500자까지 가능합니다.")
        String reason) {
}
