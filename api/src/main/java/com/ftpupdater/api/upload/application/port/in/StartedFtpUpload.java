package com.ftpupdater.api.upload.application.port.in;

/**
 * FTP 직접 올리기 시작 결과.
 *
 * @param uploadId  올리기 번호. 완료를 알릴 때 씁니다.
 * @param ftpFolder FTP 서버에서 파일을 넣을 폴더
 */
public record StartedFtpUpload(String uploadId, String ftpFolder) {
}
