package com.ftpupdater.api.upload.application.port.out;

import java.util.OptionalLong;

/**
 * [출력 포트] 앱이 저장소에 직접 올리는 일 (S3 허가증 주소, adapter/out/s3).
 * 저장소가 SFTP 이면 이 포트를 구현한 것이 없습니다. (그때는 서버가 받아서 저장하는 중계 방식)
 *
 * 앱은 진짜 자리가 아니라 업로드마다 다른 "받는 자리"에 올립니다.
 * 진짜 자리로 옮기는 일(moveIntoPlace)은 서버만 합니다. 그래서 서버가 확인하고 기록하기 전에는
 * 진짜 파일이 바뀌지 않습니다.
 *
 * 모든 메서드는 실패하면 FileStorageException 을 던집니다.
 */
public interface DirectUploadPort {

    /**
     * 이 업로드의 받는 자리에 fileSize 바이트를 올릴 수 있는 허가증 주소를 만듭니다.
     * 저장소와 통신하지 않고 서버가 혼자 서명해서 만듭니다.
     */
    DirectUploadTarget createUploadTarget(String uploadId, long fileSize);

    /** 받는 자리에 올라온 파일의 크기. 아직 안 올라왔으면 비어 있음 */
    OptionalLong findReceivedSize(String uploadId);

    /** 받는 자리의 파일을 진짜 자리(folderPath/fileName)로 옮깁니다. 같은 이름 파일이 있으면 바꿔 씁니다. */
    void moveIntoPlace(String uploadId, String folderPath, String fileName);

    /** 받는 자리의 파일을 지웁니다. 없으면 아무 일도 하지 않습니다. */
    void deleteReceived(String uploadId);
}
