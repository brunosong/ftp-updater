package com.ftpupdater.api.file.domain;

import com.ftpupdater.api.file.FolderPaths;

import java.time.Instant;

/**
 * "옮기겠다고 했지만 아직 기록까지 끝나지 않은" 파일 하나 또는 폴더 하나.
 * 저장소에서 옮기기 전에 먼저 적어 두어서, 중간에 서버가 꺼져도 누가 옮겼는지 잃어버리지 않습니다.
 *
 * @param moveId           작업 번호 (UUID). 이번에 옮긴 파일들의 기록이 모두 같은 번호를 가집니다.
 * @param username         옮기는 사람의 아이디 (토큰에서)
 * @param displayName      옮기는 사람의 이름
 * @param isFolder         폴더 통째로면 true, 파일 하나면 false
 * @param folderPath       원래 있던 폴더. 폴더를 옮기면 그 폴더의 위 폴더
 * @param name             옮기는 파일 또는 폴더의 이름
 * @param targetFolderPath 옮겨 갈 폴더
 * @param fileSize         파일 크기 (폴더면 0)
 * @param clientIp         접속 IP
 * @param clientVersion    클라이언트 프로그램 버전 (모르면 null)
 * @param requestedAt      옮기겠다고 한 시각 (서버 시각). 기록의 "언제"도 이 시각
 */
public record PendingMove(String moveId, String username, String displayName, boolean isFolder,
                          String folderPath, String name, String targetFolderPath, long fileSize,
                          String clientIp, String clientVersion, Instant requestedAt) {

    /** 원래 위치: "/a" 의 "계약서.pdf" → "/a/계약서.pdf" */
    public String oldPath() {
        return FolderPaths.child(folderPath, name);
    }

    /** 옮긴 뒤 위치: "/b" 로 옮기면 → "/b/계약서.pdf" */
    public String newPath() {
        return FolderPaths.child(targetFolderPath, name);
    }
}
