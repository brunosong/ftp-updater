package com.ftpupdater.api.download.application.port.in;

import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.file.StoredFile;
import java.io.OutputStream;

/**
 * [입력 포트] 파일 내려받기. 두 가지 길이 있습니다.
 *   - 직접 (S3): startDirect 로 허가증 주소를 받아 앱이 저장소에서 바로 받음. 서버는 허락·기록만
 *   - 중계 (SFTP, 또는 예전 앱): download 로 서버가 저장소에서 읽어서 흘려보냄
 */
public interface DownloadFileUseCase {

    /**
     * 파일 목록(DB)에서 파일을 찾습니다. 내용을 보내기 "전에" 없는 파일인지 먼저 알려고 씁니다.
     *
     * @throws StoredFileNotFoundException 목록에 없을 때
     */
    StoredFile findFile(Requester requester, String folderPath, String fileName);

    /**
     * 파일 내용을 out 으로 보냅니다. (메모리에 다 올리지 않고 읽는 대로 보냄)
     *
     * @throws StoredFileNotFoundException 목록에 없을 때
     */
    void download(Requester requester, String folderPath, String fileName, OutputStream out);

    /**
     * 직접 내려받기를 시작합니다. 목록에 있는 파일이면 허가증 주소를 만들고, 그 자리에서 내려받기 기록을 남깁니다.
     * 저장소가 SFTP 이면 relayOnly (크기만 알려 주고 기록하지 않음. 앱이 중계로 받을 때 기록)
     *
     * @throws StoredFileNotFoundException 목록에 없을 때 (목록에 없는 파일의 주소는 만들지 않음)
     */
    StartedDownload startDirect(Requester requester, String folderPath, String fileName);
}
