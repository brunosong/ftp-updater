package com.ftpupdater.api.upload.application.port.out;

/**
 * [출력 포트] 앱이 저장소에서 직접 내려받는 일 (S3 허가증 주소, adapter/out/s3).
 * 저장소가 SFTP 이면 이 포트를 구현한 것이 없습니다. (그때는 서버가 읽어서 보내는 중계 방식)
 *
 * 실패하면 FileStorageException 을 던집니다.
 */
public interface DirectDownloadPort {

    /**
     * 진짜 자리의 파일(folderPath/fileName)을 GET 할 수 있는 허가증 주소를 만듭니다.
     * 저장소와 통신하지 않고 서버가 혼자 서명해서 만듭니다.
     */
    DirectDownloadTarget createDownloadTarget(String folderPath, String fileName);
}
