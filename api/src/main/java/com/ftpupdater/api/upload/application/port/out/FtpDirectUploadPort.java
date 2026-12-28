package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.file.StorageFileState;
import com.ftpupdater.api.upload.domain.FtpConnection;
import com.ftpupdater.api.upload.domain.PendingFtpUpload;

import java.util.Optional;

/**
 * [출력 포트] 앱이 업체 FTP 로 직접 올리게 하는 일 (adapter/out/ftp).
 *
 * 설정 app.ftp.enabled 와 app.ftp.direct-from-client 가 모두 true 일 때만 구현한 것이 있습니다.
 * 없으면 앱은 예전처럼 서버를 거쳐 올립니다. (RelayUploadPort)
 */
public interface FtpDirectUploadPort {

    /** 앱에 내려줄 접속 정보 (비밀값) */
    FtpConnection connection();

    /** 프로그램의 폴더(/영상) → FTP 서버의 폴더 */
    String ftpFolder(String folderPath);

    /** 저장소에 지금 있는 파일의 상태. 없으면 비어 있음. 물어보지 못하면 FileStorageException */
    Optional<StorageFileState> findState(String folderPath, String fileName);

    /**
     * 다 들어왔는지 저장소에 몇 번 물어봅니다. (업체가 FTP → 저장소로 조금 늦게 옮길 수 있어서)
     *
     * @return 다 들어왔으면 지금 상태, 끝까지 안 들어왔으면 비어 있음. 물어보지 못하면 FileStorageException
     */
    Optional<StorageFileState> waitForArrival(PendingFtpUpload pending);
}
