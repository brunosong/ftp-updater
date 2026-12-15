package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.upload.domain.UploadRecord;

/**
 * [입력 포트] 업로드 실패 알리기: 클라이언트 쪽 문제로 파일을 못 보냈을 때 기록을 "실패"로 끝냅니다.
 * (예: 업로드를 시작한 뒤 내 PC의 파일이 지워지거나 열리지 않을 때)
 * requesterUsername 은 요청한 사람(토큰에서 꺼낸 값)이고, 본인 기록만 바꿀 수 있습니다.
 */
public interface FailUploadUseCase {

    UploadRecord fail(long uploadId, String requesterUsername, String reason);
}
