package com.ftpupdater.admin.event.adapter.out.persistence;

import com.ftpupdater.admin.event.application.port.out.EventTargetChangePort;
import com.ftpupdater.admin.event.domain.EventTargetChange;
import com.ftpupdater.admin.event.domain.EventTargetChangeAction;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.util.List;

/** [출력 어댑터] 보낼 곳 변경 기록을 DB 에 남기고 읽습니다. 고치거나 지우는 SQL 은 두지 않습니다. */
@Component
class EventTargetChangePersistenceAdapter implements EventTargetChangePort {

    private static final RowMapper<EventTargetChange> CHANGE = (row, rowNumber) -> new EventTargetChange(
            row.getLong("id"), row.getTimestamp("changed_at").toInstant(),
            row.getString("changed_by_username"), row.getString("changed_by_name"), row.getString("client_ip"),
            EventTargetChangeAction.valueOf(row.getString("action")),
            row.getLong("target_id"), row.getString("target_name"), row.getString("detail"));

    private final JdbcTemplate jdbc;

    EventTargetChangePersistenceAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(EventTargetChange change) {
        jdbc.update("""
                INSERT INTO event_target_change_record (changed_at, changed_by_username, changed_by_name, client_ip,
                                                        action, target_id, target_name, detail)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, Timestamp.from(change.changedAt()), change.changedByUsername(), change.changedByName(), change.clientIp(),
                change.action().name(), change.targetId(), change.targetName(), change.detail());
    }

    @Override
    public List<EventTargetChange> find(Long targetId, Long beforeId, int size) {
        long before = beforeId == null ? Long.MAX_VALUE : beforeId;
        if (targetId == null) {
            return jdbc.query("SELECT * FROM event_target_change_record WHERE id < ? ORDER BY id DESC LIMIT ?", CHANGE, before, size);
        }
        return jdbc.query("SELECT * FROM event_target_change_record WHERE target_id = ? AND id < ? ORDER BY id DESC LIMIT ?",
                CHANGE, targetId, before, size);
    }
}
