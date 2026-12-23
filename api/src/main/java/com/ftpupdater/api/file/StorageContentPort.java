package com.ftpupdater.api.file;

import java.io.InputStream;
import java.io.OutputStream;

/**
 * [공개 포트] 서버가 저장소에 파일 내용을 저장하고 읽는 일. (중계 올리기·내려받기)
 * 저장소 종류(SFTP, S3)는 설정으로 정해지고, 쓰는 쪽은 몰라도 됩니다.
 *
 * 지우기와 옮기기는 여기에 없습니다. 기록이 빠지지 않게 file 모듈만 합니다. (DELETE /api/files, POST /api/files/move)
 * 저장한 뒤 목록 고치기(FileCatalog)와 기록(FileRecorder)은 부르는 쪽이 합니다.
 *
 * 모든 메서드는 실패하면 FileStorageException 을 던집니다.
 */
public interface StorageContentPort {

    /**
     * content 를 저장합니다. 폴더가 없으면 만들고, 같은 이름 파일이 있으면 바꿔 씁니다.
     * 다 받기 전에 끊기면 원래 있던 파일은 그대로 남습니다.
     *
     * @return 저장한 크기 (바이트)
     */
    long save(String folderPath, String fileName, InputStream content);

    /** 파일 내용을 읽어서 out 으로 흘려보냅니다. (메모리에 다 올리지 않음) */
    void read(String folderPath, String fileName, OutputStream out);
}
