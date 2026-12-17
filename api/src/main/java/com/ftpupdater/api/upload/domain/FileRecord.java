package com.ftpupdater.api.upload.domain;

import java.time.Instant;

/**
 * [도메인] 기록 한 줄. "누가 · 언제 · 무엇을 · 어디에 · 어떻게" 했는지 담습니다.
 * 작업(올리기, 내려받기, 삭제)이 성공한 뒤에 한 줄씩 남깁니다. 한 번 남긴 기록은 바꾸지 않습니다.
 *
 * @param id            기록 번호 (DB에 저장하기 전에는 null)
 * @param username      누가: 아이디 (서버가 로그인 토큰에서 꺼낸 값)
 * @param displayName   누가: 이름
 * @param action        어떻게: 새로 올림 / 덮어씀 / 내려받음 / 지움
 * @param folderPath    어디에: 폴더 (예: /images/banner)
 * @param fileName      무엇을: 파일 이름
 * @param fileSize      무엇을: 크기 (바이트)
 * @param clientIp      어디서: 접속 IP
 * @param clientVersion 어떻게: 클라이언트 프로그램 버전 (모르면 null)
 * @param recordedAt    언제: 서버 시각
 */
public record FileRecord(
        Long id,
        String username,
        String displayName,
        FileAction action,
        String folderPath,
        String fileName,
        long fileSize,
        String clientIp,
        String clientVersion,
        Instant recordedAt) {

    /** 새 기록을 만듭니다. 번호(id)는 DB에 저장할 때 정해집니다. */
    public static FileRecord create(String username, String displayName, FileAction action,
                                    String folderPath, String fileName, long fileSize,
                                    String clientIp, String clientVersion, Instant recordedAt) {
        return new FileRecord(null, username, displayName, action, folderPath, fileName, fileSize,
                clientIp, clientVersion, recordedAt);
    }
}
