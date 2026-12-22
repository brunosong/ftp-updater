package com.ftpupdater.api.upload.application.port.out;

import java.io.InputStream;
import java.io.OutputStream;

/**
 * [출력 포트] 실제 파일이 있는 저장소 (지금은 SFTP, adapter/out/sftp).
 * 파일은 언제나 "클라이언트 ↔ API 서버 ↔ 저장소" 로 오갑니다.
 *
 * 모든 메서드는 실패하면 FileStorageException 을 던집니다.
 */
public interface FileStoragePort {

    /**
     * content 를 저장합니다. 폴더가 없으면 만들고, 같은 이름 파일이 있으면 바꿔 씁니다.
     * 다 받기 전에 끊기면 원래 있던 파일은 그대로 남습니다.
     *
     * @return 저장한 크기 (바이트)
     */
    long save(String folderPath, String fileName, InputStream content);

    /** 파일 내용을 읽어서 out 으로 흘려보냅니다. (메모리에 다 올리지 않음) */
    void read(String folderPath, String fileName, OutputStream out);

    /** 파일을 지웁니다. 이미 없으면 아무 일도 하지 않습니다. */
    void delete(String folderPath, String fileName);

    /** 파일이 지금 저장소에 있는지 직접 물어봅니다. (끊긴 지우기를 마무리할 때) */
    boolean exists(String folderPath, String fileName);

    /**
     * folderPath 안의 name(파일 또는 폴더)을 targetFolderPath 안으로 옮깁니다. 이름은 그대로입니다.
     * 내용을 다시 복사하지 않고 위치만 바꿔서, 큰 폴더도 금방 끝납니다.
     * 옮길 곳에 같은 이름이 이미 있으면 옮기지 않고 FileStorageException 을 던집니다. (덮어쓰지 않음)
     */
    void move(String folderPath, String name, String targetFolderPath);
}
