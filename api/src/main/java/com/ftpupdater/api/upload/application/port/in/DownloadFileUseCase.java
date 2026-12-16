package com.ftpupdater.api.upload.application.port.in;

import java.io.OutputStream;

/**
 * [입력 포트] 파일 내려받기.
 *
 * 흐름:
 *   1) prepareDownload() 로 파일이 있는지 확인하고, 받을 곳을 알려줌
 *   2) 저장소 종류에 따라:
 *      - S3   : 클라이언트가 임시 내려받기 주소에서 직접 받음
 *      - SFTP : 클라이언트가 API 서버에 요청 → writeContent() 가 저장소에서 읽어 그대로 보냄
 */
public interface DownloadFileUseCase {

    /**
     * @param username 내려받는 사람 (로그용)
     * @throws StoredFileNotFoundException 저장소에 파일이 없을 때
     */
    PreparedDownload prepareDownload(String username, String folderPath, String fileName);

    /**
     * 파일 크기. 서버를 거쳐 보낼 때, 보내기 전에 파일이 있는지 확인하고 크기를 알려주는 데 씁니다.
     *
     * @throws StoredFileNotFoundException 저장소에 파일이 없을 때
     */
    long findFileSize(String folderPath, String fileName);

    /** (SFTP) 저장소에서 파일을 읽어서 out 으로 보냅니다. */
    void writeContent(String username, String folderPath, String fileName, OutputStream out);
}
