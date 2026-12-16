package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.upload.domain.UploadRecord;

/**
 * [입력 포트] 저장소의 파일 지우기. 누가 · 언제 · 무엇을 지웠는지 기록으로 남깁니다.
 */
public interface DeleteFileUseCase {

    /**
     * @return 남긴 삭제 기록 (action: DELETE)
     * @throws StoredFileNotFoundException 저장소에 파일이 없을 때 (기록은 남기지 않음)
     */
    UploadRecord delete(DeleteFileCommand command);
}
