package com.ftpupdater.api.event.adapter.out.persistence;

import com.ftpupdater.api.event.application.port.out.EventQueuePort;
import com.ftpupdater.api.event.domain.SendResult;
import com.ftpupdater.api.event.domain.WaitingEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

/**
 * [출력 어댑터] 보낼 이벤트를 가져가고 결과를 적습니다.
 *
 * 결과를 적을 때 "내가 가져간 그대로인지"(번호 + 몇 번째 시도)를 함께 봅니다.
 * 너무 오래 걸려서 다른 서버가 다시 가져갔으면, 늦게 온 결과로 그쪽 것을 덮어쓰지 않습니다.
 */
@Component
class EventQueueAdapter implements EventQueuePort {

    /**
     * 보낼 때가 된 것 가운데, 같은 파일의 앞선 이벤트가 남아 있지 않은 것.
     * "같은 파일"은 이전 자리와 새 자리를 모두 견줍니다. (/a → /b 로 옮긴 파일은 /a 의 이벤트와도 /b 의 이벤트와도 이어짐)
     * 멈춘(STOPPED) 것은 뒤를 막지 않습니다.
     *
     * 모양이 낯선 이유: 이 표는 늘 비었다 찼다 해서 DB 의 통계가 자주 틀립니다. 그때 엉뚱한 인덱스를 고르면
     * 1ms 면 될 일이 몇 초씩 걸립니다. (실제로 겪음, docs/설계-결정-기록.md T9)
     *   - (SELECT ... LIMIT 1) IS NULL : NOT EXISTS 와 뜻이 같지만, 표를 통째로 견주는 방법으로 바뀌지 않음
     *   - "earlier.id + 0", "earlier.status || ''" : 값은 그대로지만 이 칸의 인덱스는 못 쓰게 됨. 그래서 path_key 인덱스만 남음
     */
    private static final String FIND_DUE = """
            SELECT w.id FROM event_waiting w
            WHERE w.target_id = ? AND w.status <> 'STOPPED' AND w.next_attempt_at <= ?
              AND (SELECT earlier.id FROM event_waiting earlier
                   WHERE earlier.path_key = ANY (ARRAY[w.path_key, w.from_path_key]) AND earlier.status || '' <> 'STOPPED'
                     AND earlier.target_id + 0 = w.target_id AND earlier.id + 0 < w.id LIMIT 1) IS NULL
              AND (SELECT earlier.id FROM event_waiting earlier
                   WHERE earlier.from_path_key = ANY (ARRAY[w.path_key, w.from_path_key]) AND earlier.status || '' <> 'STOPPED'
                     AND earlier.target_id + 0 = w.target_id AND earlier.id + 0 < w.id LIMIT 1) IS NULL
            ORDER BY w.next_attempt_at, w.id
            LIMIT ?
            """;

    private static final String TAKE = """
            UPDATE event_waiting
            SET status = 'SENDING', next_attempt_at = ?, attempt_count = attempt_count + 1,
                first_attempt_at = coalesce(first_attempt_at, ?)
            WHERE id IN (""" + FIND_DUE + """
            )
            RETURNING id, event_id, target_id, action, folder_path, from_folder_path, file_name, file_size,
                      username, display_name, recorded_at, attempt_count, first_attempt_at
            """;

    private static final String MOVE_TO_HISTORY = """
            WITH sent AS (
                DELETE FROM event_waiting WHERE id = ? AND status = 'SENDING' AND attempt_count = ? RETURNING *
            )
            INSERT INTO event_history (id, event_id, target_id, record_id, action, folder_path, from_folder_path,
                                       file_name, attempt_count, http_status, sent_at)
            SELECT id, event_id, target_id, record_id, action, folder_path, from_folder_path,
                   file_name, attempt_count, ?, ? FROM sent
            """;

    private static final String MARK_FAILED = """
            UPDATE event_waiting
            SET status = ?, next_attempt_at = coalesce(?, next_attempt_at), last_http_status = ?, last_error = ?
            WHERE id = ? AND status = 'SENDING' AND attempt_count = ?
            """;

    private final JdbcTemplate jdbcTemplate;

    EventQueueAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public List<WaitingEvent> takeDue(long targetId, Instant now, Instant giveUpAt) {
        // 보낼 곳 줄을 잠가서, 같은 곳의 이벤트는 한 번에 한 쪽만 고르게 합니다. (잠깐만 잠그고 바로 풀림)
        // FOR UPDATE 가 아니라 FOR NO KEY UPDATE: 그래야 그동안에도 올리기·삭제가 새 이벤트를 넣을 수 있습니다.
        List<Integer> maxConcurrent = jdbcTemplate.queryForList(
                "SELECT max_concurrent FROM event_target WHERE id = ? AND enabled FOR NO KEY UPDATE", Integer.class, targetId);
        if (maxConcurrent.isEmpty()) {
            return List.of(); // 그사이 관리자가 끔
        }
        Integer sendingCount = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM event_waiting WHERE target_id = ? AND status = 'SENDING' AND next_attempt_at > ?",
                Integer.class, targetId, toUtc(now));
        int takeCount = maxConcurrent.getFirst() - sendingCount;
        if (takeCount <= 0) {
            return List.of();
        }
        // 이벤트가 많이 쌓이면 PostgreSQL 이 이 쿼리를 매번 기계어로 번역(JIT)하느라 1ms 짜리가 수백 ms 가 됩니다. 이 트랜잭션에서만 끔
        jdbcTemplate.execute("SET LOCAL jit = off");
        return jdbcTemplate.query(TAKE, EventQueueAdapter::toWaitingEvent,
                toUtc(giveUpAt), toUtc(now), targetId, toUtc(now), takeCount);
    }

    @Override
    public void markSent(WaitingEvent event, int httpStatus, Instant sentAt) {
        jdbcTemplate.update(MOVE_TO_HISTORY, event.id(), event.attemptCount(), httpStatus, toUtc(sentAt));
    }

    @Override
    public void markFailed(WaitingEvent event, SendResult result, Optional<Instant> nextAttemptAt) {
        String status = nextAttemptAt.isPresent() ? "WAITING" : "STOPPED";
        jdbcTemplate.update(MARK_FAILED, status, nextAttemptAt.map(EventQueueAdapter::toUtc).orElse(null),
                result.httpStatus(), result.error(), event.id(), event.attemptCount());
    }

    private static WaitingEvent toWaitingEvent(ResultSet row, int rowNumber) throws SQLException {
        return new WaitingEvent(row.getLong("id"), row.getString("event_id"), row.getLong("target_id"), row.getString("action"),
                row.getString("folder_path"), row.getString("from_folder_path"), row.getString("file_name"),
                row.getLong("file_size"), row.getString("username"), row.getString("display_name"),
                toInstant(row, "recorded_at"), row.getInt("attempt_count"), toInstant(row, "first_attempt_at"));
    }

    private static Instant toInstant(ResultSet row, String column) throws SQLException {
        return row.getObject(column, OffsetDateTime.class).toInstant();
    }

    private static OffsetDateTime toUtc(Instant time) {
        return time.atOffset(ZoneOffset.UTC);
    }
}
