package com.ftpupdater.api.upload.application.port.out;

import java.time.Instant;

/**
 * 저장소에서 읽은 파일 한 개의 정보.
 *
 * @param sha256Hex 저장소가 알려주는 파일 해시 (SHA-256, 소문자 16진수). 저장소가 모르면 null
 *                  (SFTP 는 모름. S3 는 올릴 때 해시를 함께 보낸 파일만 앎)
 */
public record StorageFileInfo(String name, long size, Instant modifiedAt, String sha256Hex) {
}
