package com.ftpupdater.api.upload.application.port.in;

/**
 * 동기화 결과.
 *
 * @param folderCount   훑은 폴더 수
 * @param fileCount     저장소에 있는 파일 수
 * @param addedCount    목록에 새로 넣은 파일 수
 * @param changedCount  이 프로그램을 거치지 않고 바뀐 파일 수
 * @param removedCount  저장소에서 사라져서 목록에서 뺀 파일 수
 * @param elapsedMillis 걸린 시간 (밀리초)
 */
public record SyncResult(int folderCount, long fileCount, int addedCount, int changedCount, int removedCount,
                         long elapsedMillis) {
}
