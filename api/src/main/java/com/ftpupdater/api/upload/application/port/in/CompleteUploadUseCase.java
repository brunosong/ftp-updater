package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.upload.domain.UploadRecord;

/**
 * [입력 포트] 저장소에 직접 올린 뒤 "다 올렸어요" 알리기.
 * 서버는 클라이언트 말을 그대로 믿지 않고, 저장소에 파일이 정말 있는지(크기, 해시) 확인한 뒤에만 완료로 기록합니다.
 */
public interface CompleteUploadUseCase {

    /**
     * @throws UploadedFileNotFoundException 저장소에 파일이 없을 때 (기록은 "실패"로 남음)
     * @throws ContentMismatchException      크기나 해시가 다를 때 (기록은 "실패"로 남음)
     */
    UploadRecord complete(long uploadId, String requesterUsername);
}
