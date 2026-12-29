package com.ftpupdater.api.file.application.port.out;

import com.ftpupdater.api.file.StorageContentPort;

/**
 * [출력 포트] 실제 파일이 있는 저장소 (지금은 SFTP, adapter/out/sftp).
 * 파일은 언제나 "클라이언트 ↔ API 서버 ↔ 저장소" 로 오갑니다.
 *
 * 저장·읽기는 다른 모듈도 쓰므로 공개 포트(StorageContentPort)에 있습니다.
 * 지우기·옮기기는 여기에만 둡니다. 다른 모듈이 기록 없이 파일을 지우거나 옮기지 못하게 하려는 것입니다.
 *
 * 모든 메서드는 실패하면 FileStorageException 을 던집니다.
 */
public interface FileStoragePort extends StorageContentPort {

    /** 파일을 지웁니다. 이미 없으면 아무 일도 하지 않습니다. */
    void delete(String folderPath, String fileName);

    /** 파일이 지금 저장소에 있는지 직접 물어봅니다. (끊긴 지우기를 마무리할 때) */
    boolean exists(String folderPath, String fileName);

    /**
     * folderPath 안의 name(파일 또는 폴더)을 targetFolderPath 안으로 옮깁니다. 이름은 그대로입니다.
     * 내용을 다시 복사하지 않고 위치만 바꿔서, 큰 폴더도 금방 끝납니다.
     * 옮길 곳에 같은 이름이 이미 있으면 옮기지 않고 StorageTargetExistsException 을 던집니다. (덮어쓰지 않음)
     */
    void move(String folderPath, String name, String targetFolderPath);

    /**
     * 끊긴 폴더 옮기기를 이어서 끝냅니다. 옛 자리에 남은 파일이 있으면 마저 옮깁니다.
     *
     * @return 폴더가 새 자리로 다 옮겨졌으면 true, 하나도 옮기지 않은 채 끊긴 것이면 false (이때는 옮기지 않음)
     */
    boolean continueFolderMove(String folderPath, String name, String targetFolderPath);
}
