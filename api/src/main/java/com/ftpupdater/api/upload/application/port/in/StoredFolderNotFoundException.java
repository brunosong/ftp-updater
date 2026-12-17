package com.ftpupdater.api.upload.application.port.in;

/** 옮기려는 폴더가 목록에 없을 때 (이미 옮겨졌거나 지워졌음) */
public class StoredFolderNotFoundException extends RuntimeException {

    public StoredFolderNotFoundException(String folderPath) {
        super("서버에 폴더가 없습니다. 이미 옮겨졌거나 지워졌을 수 있습니다: " + folderPath);
    }
}
