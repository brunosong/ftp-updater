package com.ftpupdater.api.upload.application.port.in;

/**
 * [입력 포트] 업로드 시작: 업로드 기록을 "업로드 중" 상태로 새로 만들고, 파일을 보낼 곳을 알려줍니다.
 */
public interface StartUploadUseCase {

    StartedUpload start(StartUploadCommand command);
}
