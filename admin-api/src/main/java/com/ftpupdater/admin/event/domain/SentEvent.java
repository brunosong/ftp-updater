package com.ftpupdater.admin.event.domain;

import java.time.Instant;

/** [도메인] 보낸 이벤트 한 줄 */
public record SentEvent(long id, String eventId, String action, String folderPath, String fromFolderPath, String fileName,
                        int attemptCount, int httpStatus, Instant sentAt) {
}
