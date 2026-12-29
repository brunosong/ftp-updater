package com.ftpupdater.admin.event.domain;

import java.time.Instant;

/**
 * [도메인] 아직 못 보낸 이벤트 한 줄.
 *
 * @param status         WAITING(기다림), SENDING(보내는 중), STOPPED(하루 동안 실패해서 멈춤)
 * @param nextAttemptAt  다음에 보낼 시각 (멈춘 것은 뜻이 없음)
 * @param attemptCount   지금까지 보내 본 횟수
 * @param lastHttpStatus 마지막 답 (답을 못 받았거나 아직 안 보냈으면 null)
 * @param lastError      마지막으로 실패한 이유 (아직 안 보냈으면 null)
 */
public record UnsentEvent(long id, String eventId, String action, String folderPath, String fromFolderPath, String fileName,
                          String username, String displayName, Instant recordedAt, String status, Instant nextAttemptAt,
                          int attemptCount, Integer lastHttpStatus, String lastError) {
}
