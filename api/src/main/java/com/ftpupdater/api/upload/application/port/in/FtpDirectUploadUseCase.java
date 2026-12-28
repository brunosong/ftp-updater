package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.upload.domain.FtpConnection;

import java.util.Optional;

/**
 * [입력 포트] 트랜스코딩 파일을 앱이 업체 FTP 로 직접 올리기. 파일 내용은 이 서버를 지나가지 않습니다.
 *
 *   0) findConnection : 로그인한 뒤 한 번. FTP 접속 정보를 받아 감
 *   1) start          : 폴더 권한 확인 → 저장소의 지금 상태를 적어 둠
 *   2) (앱이 업체 FTP 로 직접 올림)
 *   3) complete       : 저장소를 보고 정말 바뀌었는지 확인 → 목록 고침 → 기록
 */
public interface FtpDirectUploadUseCase {

    /** 트랜스코딩으로 올릴 수 있는 사람에게만 줍니다. 권한이 없거나 이 방식을 켜지 않았으면 비어 있음 */
    Optional<FtpConnection> findConnection(Requester requester);

    StartedFtpUpload start(Requester requester, String folderPath, String fileName, long fileSize);

    /** @return 남긴 기록 (action 이 NEW 또는 OVERWRITE) */
    FileRecord complete(Requester requester, String uploadId);
}
