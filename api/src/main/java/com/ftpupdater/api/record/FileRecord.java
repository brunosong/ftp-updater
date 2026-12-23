package com.ftpupdater.api.record;

import com.ftpupdater.api.common.request.UploadMode;
import java.time.Instant;

/**
 * [도메인] 기록 한 줄. "누가 · 언제 · 무엇을 · 어디에 · 어떻게" 했는지 담습니다.
 * 작업(올리기, 내려받기, 삭제, 옮기기)이 성공한 뒤에 한 줄씩 남깁니다. 한 번 남긴 기록은 바꾸지 않습니다.
 *
 * 옮기기는 파일마다 한 줄씩 남깁니다. (폴더를 옮기면 그 안의 파일 수만큼)
 * 그래서 파일 이름으로 검색하면 그 파일이 언제 어디서 어디로 옮겨졌는지도 나옵니다.
 *
 * @param id            기록 번호 (DB에 저장하기 전에는 null)
 * @param username      누가: 아이디 (서버가 로그인 토큰에서 꺼낸 값)
 * @param displayName   누가: 이름
 * @param action        어떻게: 새로 올림 / 덮어씀 / 내려받음 / 지움
 * @param folderPath    어디에: 폴더 (예: /images/banner). 옮기기면 옮겨 간 폴더
 * @param fileName      무엇을: 파일 이름
 * @param fileSize      무엇을: 크기 (바이트)
 * @param clientIp      어디서: 접속 IP
 * @param clientVersion 어떻게: 클라이언트 프로그램 버전 (모르면 null)
 * @param recordedAt    언제: 서버 시각
 * @param fromFolderPath 옮기기만: 원래 있던 폴더 (다른 작업은 null)
 * @param moveId         옮기기만: 한 번에 옮긴 파일들이 같이 가지는 작업 번호 (다른 작업은 null)
 * @param uploadMode     올리기만: 어느 접속으로 올렸는지. 다른 작업과, 접속을 고르기 전(V9)의 옛 기록은 null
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
        Instant recordedAt,
        String fromFolderPath,
        String moveId,
        UploadMode uploadMode) {

    /** 올리기 기록을 만듭니다. (action 은 NEW 또는 OVERWRITE) */
    public static FileRecord createUpload(String username, String displayName, FileAction action, UploadMode uploadMode,
                                          String folderPath, String fileName, long fileSize,
                                          String clientIp, String clientVersion, Instant recordedAt) {
        return new FileRecord(null, username, displayName, action, folderPath, fileName, fileSize,
                clientIp, clientVersion, recordedAt, null, null, uploadMode);
    }

    /** 내려받기·삭제 기록을 만듭니다. 번호(id)는 DB에 저장할 때 정해집니다. */
    public static FileRecord create(String username, String displayName, FileAction action,
                                    String folderPath, String fileName, long fileSize,
                                    String clientIp, String clientVersion, Instant recordedAt) {
        return new FileRecord(null, username, displayName, action, folderPath, fileName, fileSize,
                clientIp, clientVersion, recordedAt, null, null, null);
    }

    /** 옮기기 기록을 만듭니다. folderPath 는 옮겨 간 폴더, fromFolderPath 는 원래 있던 폴더입니다. */
    public static FileRecord createMove(String username, String displayName,
                                        String fromFolderPath, String folderPath, String fileName, long fileSize,
                                        String clientIp, String clientVersion, Instant recordedAt, String moveId) {
        return new FileRecord(null, username, displayName, FileAction.MOVE, folderPath, fileName, fileSize,
                clientIp, clientVersion, recordedAt, fromFolderPath, moveId, null);
    }
}
