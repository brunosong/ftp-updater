package com.ftpupdater.api.upload.domain;

import com.ftpupdater.api.record.FileAction;

import java.time.Instant;

/**
 * 앱이 다 올렸다고 알려서 "마무리 중"인 직접 올리기 하나.
 * 진짜 자리로 옮기기 전에 먼저 적어 두어서, 중간에 서버가 꺼져도 누가 올렸는지 잃어버리지 않습니다.
 *
 * @param uploadId      업로드 번호 (UUID). 저장소의 받는 자리 이름에도 씀
 * @param username      올린 사람의 아이디 (토큰에서)
 * @param displayName   올린 사람의 이름
 * @param clientIp      접속 IP
 * @param clientVersion 클라이언트 프로그램 버전 (모르면 null)
 * @param folderPath    올릴 폴더
 * @param fileName      올릴 파일 이름
 * @param fileSize      파일 크기 (바이트)
 * @param action        마무리를 시작할 때 본 것: 새로 올림(NEW)인지 덮어씀(OVERWRITE)인지
 * @param finishingAt   마무리를 시작한 시각 (서버 시각). 기록의 "언제"도 이 시각
 */
public record FinishingUpload(String uploadId, String username, String displayName, String clientIp, String clientVersion,
                              String folderPath, String fileName, long fileSize, FileAction action, Instant finishingAt) {
}
