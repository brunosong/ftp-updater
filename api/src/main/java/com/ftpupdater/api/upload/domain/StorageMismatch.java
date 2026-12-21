package com.ftpupdater.api.upload.domain;

import java.time.Instant;

/**
 * [도메인] 저장소 점검에서 찾은 어긋난 곳 하나. 관리자 페이지에 보여줍니다.
 *
 * @param id          번호 (저장 전에는 null)
 * @param scanId      찾은 점검 작업 번호
 * @param kind        어긋난 모양
 * @param folderPath  폴더 (UNSUPPORTED_NAME 이면 null)
 * @param fileName    파일 이름 (UNSUPPORTED_NAME 이면 저장소의 이름 그대로)
 * @param storageSize 저장소의 크기 (저장소에 없으면 null)
 * @param listSize    목록(DB)의 크기 (목록에 없으면 null)
 * @param foundAt     찾은 시각 (서버 시각)
 */
public record StorageMismatch(Long id, long scanId, MismatchKind kind, String folderPath, String fileName,
                              Long storageSize, Long listSize, Instant foundAt) {
}
