package com.ftpupdater.api.record.application.port.in;

import java.time.Instant;

/**
 * 기록 목록에서 "어디까지 봤나". 다음 페이지는 이 기록 바로 다음(더 오래된 것)부터입니다.
 *
 * 시각만 쓰지 않는 이유: 폴더를 옮기면 여러 기록의 시각이 똑같습니다. 번호까지 있어야 빠뜨리거나 두 번 보여 주지 않습니다.
 * 번호만 쓰지 않는 이유: 서버가 여러 대면 번호를 50개씩 미리 받아 쓰므로 번호 순서와 시각 순서가 다를 수 있습니다.
 *
 * @param recordedAt 지난 목록 마지막 기록의 시각
 * @param id         지난 목록 마지막 기록의 번호
 */
public record FileRecordPosition(Instant recordedAt, long id) {
}
