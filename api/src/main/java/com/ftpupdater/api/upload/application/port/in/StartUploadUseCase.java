package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.upload.domain.UploadRecord;

/**
 * [입력 포트] 업로드 시작: 업로드 기록을 "업로드 중" 상태로 새로 만듭니다.
 */
public interface StartUploadUseCase {

    UploadRecord start(StartUploadCommand command);
}
