package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.upload.domain.UploadRecord;

/**
 * [입력 포트] 업로드 끝내기: 기록을 "완료" 또는 "실패"로 바꿉니다.
 * requesterUsername 은 요청한 사람(토큰에서 꺼낸 값)이고, 본인 기록만 바꿀 수 있습니다.
 */
public interface FinishUploadUseCase {

    UploadRecord complete(long uploadId, String requesterUsername);

    UploadRecord fail(long uploadId, String requesterUsername, String reason);
}
