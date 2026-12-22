package com.ftpupdater.api.upload.application.port.out;

import java.util.Optional;

/**
 * [출력 포트] 저장소에 파일이 지금 어떤 상태로 있는지 직접 물어봅니다. (S3, adapter/out/s3)
 * FTP 로 보낸 결과를 알 수 없을 때, 정말 들어갔는지 확인하는 데 씁니다.
 */
public interface StorageFileStatePort {

    /** 파일이 없으면 비어 있음. 저장소에 물어보지 못하면 FileStorageException */
    Optional<StorageFileState> findState(String folderPath, String fileName);
}
