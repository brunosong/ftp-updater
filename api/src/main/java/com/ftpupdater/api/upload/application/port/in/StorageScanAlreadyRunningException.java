package com.ftpupdater.api.upload.application.port.in;

/** 같은 범위(저장소 전체 / 같은 폴더)에 끝나지 않은 저장소 점검이 이미 있을 때 */
public class StorageScanAlreadyRunningException extends RuntimeException {

    public StorageScanAlreadyRunningException(String folderPath) {
        super(messageFor(folderPath));
    }

    private static String messageFor(String folderPath) {
        if (folderPath == null) {
            return "저장소 전체를 보는 점검이 이미 진행 중입니다. 끝난 뒤에 다시 시작해 주세요.";
        }
        return "이 폴더는 이미 불러오는 중입니다: " + folderPath + " (잠시 뒤 새로고침해 보세요)";
    }
}
