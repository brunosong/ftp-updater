package com.ftpupdater.admin.event.adapter.out.persistence;

import com.ftpupdater.admin.event.application.port.out.UnsentEventPort;
import com.ftpupdater.admin.event.domain.EventCounts;
import com.ftpupdater.admin.event.domain.SentEvent;
import com.ftpupdater.admin.event.domain.UnsentEvent;
import com.ftpupdater.admin.event.domain.UnsentKind;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

/**
 * [출력 어댑터] 못 보낸 이벤트(event_waiting)와 보낸 이벤트(event_history)를 읽고, 다시 보내게 하거나 버립니다.
 *
 * 받는 쪽이 오래 꺼져 있으면 수백만 줄이 쌓일 수 있어서:
 *   - 상태(status)는 물음표로 넣지 않고 SQL 에 그대로 적습니다. 그래야 상태별로 만들어 둔 인덱스를 탑니다.
 *   - 워커가 지금 잡고 있는 줄은 기다리지 않고 건너뜁니다. (SKIP LOCKED)
 */
@Component
class EventRowPersistenceAdapter implements UnsentEventPort {

    private static final String STOPPED = "status = 'STOPPED'";      // idx_event_waiting_stopped
    private static final String NOT_STOPPED = "status <> 'STOPPED'"; // idx_event_waiting_due

    /** 보낼 곳(t) 한 줄에 붙여 읽는 개수. LIMIT 까지만 세서 아무리 쌓여도 빠릅니다. */
    static final String COUNT_COLUMNS = countColumn(NOT_STOPPED, "waiting_count") + ", " + countColumn(STOPPED, "stopped_count");

    private static final RowMapper<UnsentEvent> UNSENT = (row, rowNumber) -> new UnsentEvent(
            row.getLong("id"), row.getString("event_id"), row.getString("action"),
            row.getString("folder_path"), row.getString("from_folder_path"), row.getString("file_name"),
            row.getString("username"), row.getString("display_name"), row.getTimestamp("recorded_at").toInstant(),
            row.getString("status"), row.getTimestamp("next_attempt_at").toInstant(), row.getInt("attempt_count"),
            row.getObject("last_http_status", Integer.class), row.getString("last_error"));

    private static final RowMapper<SentEvent> SENT = (row, rowNumber) -> new SentEvent(
            row.getLong("id"), row.getString("event_id"), row.getString("action"),
            row.getString("folder_path"), row.getString("from_folder_path"), row.getString("file_name"),
            row.getInt("attempt_count"), row.getInt("http_status"), row.getTimestamp("sent_at").toInstant());

    /** 멈췄던 것은 하루를 처음부터 다시 셉니다. 기다리던 것은 보낼 시각만 당깁니다. */
    private static final String RESEND = """
            UPDATE event_waiting
            SET attempt_count = CASE WHEN status = 'STOPPED' THEN 0 ELSE attempt_count END,
                first_attempt_at = CASE WHEN status = 'STOPPED' THEN NULL ELSE first_attempt_at END,
                status = 'WAITING', next_attempt_at = ?
            WHERE id = ANY (ARRAY(%s))
            RETURNING folder_path, file_name
            """;

    private static final String DELETE = "DELETE FROM event_waiting WHERE id = ANY (ARRAY(%s)) RETURNING folder_path, file_name";

    private static final String PICKED = "SELECT id FROM event_waiting WHERE target_id = ? AND id = ANY (?) "
            + "AND status <> 'SENDING' ORDER BY id FOR UPDATE SKIP LOCKED";
    private static final String ALL_STOPPED = "SELECT id FROM event_waiting WHERE target_id = ? AND " + STOPPED
            + " ORDER BY id LIMIT ? FOR UPDATE SKIP LOCKED";
    private static final String ALL_WAITING = "SELECT id FROM event_waiting WHERE target_id = ? AND status = 'WAITING' AND "
            + NOT_STOPPED + " ORDER BY next_attempt_at, id LIMIT ? FOR UPDATE SKIP LOCKED";

    private static final RowMapper<String> FILE_PATH = (row, rowNumber) -> {
        String folderPath = row.getString("folder_path");
        return (folderPath.equals("/") ? "" : folderPath) + "/" + row.getString("file_name");
    };

    private final JdbcTemplate jdbc;

    EventRowPersistenceAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ───────── 보기 ─────────

    @Override
    public EventCounts count(long targetId) {
        List<EventCounts> counts = jdbc.query("SELECT " + COUNT_COLUMNS + " FROM event_target t WHERE t.id = ?",
                (row, rowNumber) -> new EventCounts(row.getInt("waiting_count"), row.getInt("stopped_count")), targetId);
        return counts.isEmpty() ? new EventCounts(0, 0) : counts.getFirst();
    }

    @Override
    public List<UnsentEvent> findUnsent(long targetId, UnsentKind kind, Instant afterTime, Long afterId, int size) {
        long after = afterId == null ? 0 : afterId;
        if (kind == UnsentKind.STOPPED) {
            return jdbc.query("SELECT * FROM event_waiting WHERE target_id = ? AND " + STOPPED + " AND id > ? ORDER BY id LIMIT ?",
                    UNSENT, targetId, after, size);
        }
        Instant time = afterTime == null ? Instant.EPOCH : afterTime;
        return jdbc.query("SELECT * FROM event_waiting WHERE target_id = ? AND " + NOT_STOPPED
                        + " AND (next_attempt_at, id) > (?, ?) ORDER BY next_attempt_at, id LIMIT ?",
                UNSENT, targetId, Timestamp.from(time), after, size);
    }

    /** (target_id, sent_at, id) 인덱스를 달마다 거꾸로 읽어 size 개만 가져옵니다. */
    @Override
    public List<SentEvent> findSent(long targetId, Instant beforeTime, Long beforeId, int size) {
        if (beforeTime == null || beforeId == null) {
            return jdbc.query("SELECT * FROM event_history WHERE target_id = ? ORDER BY sent_at DESC, id DESC LIMIT ?",
                    SENT, targetId, size);
        }
        return jdbc.query("SELECT * FROM event_history WHERE target_id = ? AND (sent_at, id) < (?, ?) "
                + "ORDER BY sent_at DESC, id DESC LIMIT ?", SENT, targetId, Timestamp.from(beforeTime), beforeId, size);
    }

    // ───────── 다시 보내기, 버리기 ─────────

    @Override
    public List<String> resend(long targetId, List<Long> eventIds, Instant now) {
        return jdbc.query(RESEND.formatted(PICKED), FILE_PATH, Timestamp.from(now), targetId, eventIds.toArray(new Long[0]));
    }

    @Override
    public List<String> resendStopped(long targetId, int limit, Instant now) {
        return jdbc.query(RESEND.formatted(ALL_STOPPED), FILE_PATH, Timestamp.from(now), targetId, limit);
    }

    @Override
    public List<String> delete(long targetId, List<Long> eventIds) {
        return jdbc.query(DELETE.formatted(PICKED), FILE_PATH, targetId, eventIds.toArray(new Long[0]));
    }

    @Override
    public List<String> deleteAll(long targetId, UnsentKind kind, int limit) {
        String all = kind == UnsentKind.STOPPED ? ALL_STOPPED : ALL_WAITING;
        return jdbc.query(DELETE.formatted(all), FILE_PATH, targetId, limit);
    }

    private static String countColumn(String condition, String name) {
        return "(SELECT count(*) FROM (SELECT 1 FROM event_waiting WHERE target_id = t.id AND " + condition
                + " LIMIT " + EventCounts.LIMIT + ") few) AS " + name;
    }
}
