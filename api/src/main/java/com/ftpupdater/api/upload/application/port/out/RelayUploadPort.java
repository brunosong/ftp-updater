package com.ftpupdater.api.upload.application.port.out;

import java.io.InputStream;

/**
 * [출력 포트] 올리기만 저장소가 아닌 다른 길로 보내는 일 (업체 FTP 업로드 서버, adapter/out/ftp).
 *
 * 왜 따로 있나: 업체는 FTP 로 올린 파일만 트랜스코딩(동영상 변환)을 해 줍니다. S3 로 바로 넣으면 변환되지 않습니다.
 * 그래서 트랜스코딩 접속의 올리기는 FTP 로, 내려받기·지우기·옮기기는 S3 로 합니다. FTP 로 올린 파일은 S3 저장소에서도 보입니다.
 *
 * 설정 app.ftp.enabled 가 true 가 아니면 이 포트를 구현한 것이 없습니다.
 */
public interface RelayUploadPort {

    /**
     * content 를 끝까지 받은 뒤 보냅니다. 폴더가 없으면 만들고, 같은 이름 파일이 있으면 바꿔 씁니다.
     * 사용자에게서 다 받기 전에 끊기면 아무것도 보내지 않습니다. (원래 있던 파일은 그대로)
     * 보내는 도중 실패해도 저장소에 정말 들어갔으면 성공으로 봅니다. (기록이 빠지지 않게 저장소에 확인)
     * 실패하면 FileStorageException, 바빠서 차례가 안 오면 StorageBusyException 을 던집니다.
     *
     * @return 보낸 크기 (바이트)
     */
    long save(String folderPath, String fileName, InputStream content);
}
