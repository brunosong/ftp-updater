package com.ftpupdater.api.event.domain;

import com.ftpupdater.api.record.FileRecord;

/**
 * 새로 등록할 이벤트 하나. (기록 하나 × 보낼 곳 하나)
 *
 * @param eventId  받는 쪽이 두 번 온 것을 거르는 번호 (UUID). 다시 보내도 그대로
 * @param targetId 보낼 곳 번호
 * @param record   어떤 일이 있었나
 */
public record NewEvent(String eventId, long targetId, FileRecord record) {
}
