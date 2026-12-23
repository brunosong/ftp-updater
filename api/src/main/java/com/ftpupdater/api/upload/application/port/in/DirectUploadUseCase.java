package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.common.request.UploadMode;
import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.record.FileRecord;


/**
 * [입력 포트] 직접 올리기: 파일 내용은 앱 → 저장소로 바로 가고, 서버는 허락·확인·기록만 합니다.
 *
 *   1) start    : 권한 확인 → 올리는 중 요청을 남김 → 허가증 주소를 돌려줌
 *   2) (앱이 주소로 저장소에 직접 올림)
 *   3) complete : 저장소에 정말 올라왔는지 서버가 확인 → 진짜 자리로 옮김 → 목록 고침 → 기록
 *
 * 트랜스코딩 접속이거나 저장소가 SFTP 이면 직접 올리기를 하지 않습니다. 그때 start 는 "중계로 올리세요" 를 돌려줍니다.
 */
public interface DirectUploadUseCase {

    StartedUpload start(Requester requester, UploadMode mode, String folderPath, String fileName, long fileSize);

    /** @return 남긴 기록 (action 이 NEW 또는 OVERWRITE) */
    FileRecord complete(Requester requester, String uploadId);
}
