package com.ftpupdater.api.upload.application.port.in;

/**
 * 옮기기 결과.
 *
 * @param moveId    작업 번호. 이번에 옮긴 파일들의 기록이 모두 이 번호를 가집니다.
 * @param newPath   옮긴 뒤의 경로 (파일이면 "/b/a.txt", 폴더면 "/b/사진")
 * @param fileCount 옮긴 파일 수 (= 남긴 기록 줄 수)
 */
public record MoveResult(String moveId, String newPath, int fileCount) {
}
