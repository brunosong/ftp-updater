package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.upload.application.port.out.UploadTarget;
import com.ftpupdater.api.upload.domain.UploadRecord;

/** 업로드 시작 결과: 만들어진 기록 + 파일을 보낼 곳 */
public record StartedUpload(UploadRecord record, UploadTarget target) {
}
