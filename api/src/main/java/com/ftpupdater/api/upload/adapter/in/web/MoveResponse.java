package com.ftpupdater.api.upload.adapter.in.web;

/**
 * 옮기기 응답 (JSON).
 *
 * @param moveId    작업 번호. 이번에 옮긴 파일들의 기록이 모두 이 번호를 가집니다.
 * @param newPath   옮긴 뒤의 경로
 * @param fileCount 옮긴 파일 수 (= 남긴 기록 줄 수)
 */
record MoveResponse(String moveId, String newPath, int fileCount) {
}
