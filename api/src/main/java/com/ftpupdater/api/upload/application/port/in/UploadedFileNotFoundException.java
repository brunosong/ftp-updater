package com.ftpupdater.api.upload.application.port.in;

/** "다 올렸어요" 했는데 저장소에 그 파일이 없거나, 이번 업로드 전부터 있던 파일일 때 */
public class UploadedFileNotFoundException extends RuntimeException {

    public UploadedFileNotFoundException(String folderPath, String fileName) {
        super("저장소에 올라온 파일이 없습니다: " + folderPath + "/" + fileName);
    }
}
