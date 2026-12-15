package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.upload.domain.UploadRecord;

import java.io.InputStream;

/**
 * [입력 포트] 파일 내용 올리기: 받은 파일을 저장소(SFTP)에 저장하고 기록을 끝냅니다.
 *
 *   - 저장에 성공하고 내용이 시작 때 알린 해시와 같으면 → 기록 "완료"
 *   - 해시가 다르면 → 기록 "실패" + ContentMismatchException
 *   - 저장소 오류면 → 기록 "실패" + FileStorageException
 *
 * 본인이 시작한, 아직 끝나지 않은 기록만 가능합니다.
 */
public interface UploadContentUseCase {

    UploadRecord uploadContent(long uploadId, String requesterUsername, InputStream content);
}
