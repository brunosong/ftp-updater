package com.ftpupdater.api.upload.application.port.out;

import java.time.Instant;

/** 저장소(SFTP)에서 읽은 파일 한 개의 정보 */
public record StorageFileInfo(String name, long size, Instant modifiedAt) {
}
