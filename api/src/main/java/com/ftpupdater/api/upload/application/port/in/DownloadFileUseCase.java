package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.upload.domain.StoredFile;

import java.io.OutputStream;

/**
 * [입력 포트] 파일 내려받기. 저장소에서 읽어서 그대로 흘려보내고, 기록을 남깁니다.
 */
public interface DownloadFileUseCase {

    /**
     * 파일 목록(DB)에서 파일을 찾습니다. 내용을 보내기 "전에" 없는 파일인지 먼저 알려고 씁니다.
     *
     * @throws StoredFileNotFoundException 목록에 없을 때
     */
    StoredFile findFile(String folderPath, String fileName);

    /**
     * 파일 내용을 out 으로 보냅니다. (메모리에 다 올리지 않고 읽는 대로 보냄)
     *
     * @throws StoredFileNotFoundException 목록에 없을 때
     */
    void download(Requester requester, String folderPath, String fileName, OutputStream out);
}
