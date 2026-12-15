package com.ftpupdater.api.upload.application.port.out;

import java.io.InputStream;

/**
 * [출력 포트] 파일 저장소에 파일 저장하기.
 * 지금 구현은 SFTP(adapter/out/sftp)입니다. 나중에 오브젝트 스토리지로 바꾸면 이 포트의 구현만 바꾸면 됩니다.
 */
public interface FileStoragePort {

    /**
     * content 를 folderPath 폴더에 fileName 으로 저장합니다. 폴더가 없으면 만듭니다.
     *
     * 안전하게 저장하는 순서:
     *   1) 먼저 "임시 이름"으로 끝까지 받습니다.
     *   2) checkBeforeReplace 를 실행합니다. (예외를 던지면 임시 파일을 지우고 그 예외를 그대로 던짐)
     *   3) 통과하면 진짜 이름으로 바꿉니다. 같은 이름 파일이 있으면 교체합니다.
     * 그래서 전송이 중간에 끊기거나 내용이 틀린 파일이 진짜 이름으로 남지 않습니다.
     *
     * @throws FileStorageException 저장소 접속, 전송 등이 실패했을 때
     */
    void store(String folderPath, String fileName, InputStream content, Runnable checkBeforeReplace);
}
