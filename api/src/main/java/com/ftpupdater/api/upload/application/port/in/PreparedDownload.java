package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.upload.application.port.out.DownloadTarget;

/**
 * 내려받기 준비 결과: 받을 파일의 크기와, 파일을 받을 곳.
 * 클라이언트는 다 받은 뒤 크기가 fileSize 와 같은지 확인합니다.
 */
public record PreparedDownload(String folderPath, String fileName, long fileSize, DownloadTarget target) {
}
