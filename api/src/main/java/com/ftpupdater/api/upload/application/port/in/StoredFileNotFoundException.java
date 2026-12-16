package com.ftpupdater.api.upload.application.port.in;

/** 내려받거나 지우려는 파일이 저장소에 없을 때 (이미 지워졌거나, 이름이 틀림) */
public class StoredFileNotFoundException extends RuntimeException {

    public StoredFileNotFoundException(String folderPath, String fileName) {
        super("서버에 파일이 없습니다. 이미 지워졌을 수 있습니다: " + folderPath + "/" + fileName);
    }
}
