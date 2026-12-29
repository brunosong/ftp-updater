package com.ftpupdater.admin.event.adapter.out.persistence;

import com.ftpupdater.admin.event.application.port.out.EventTargetPort;
import com.ftpupdater.admin.event.domain.EventCounts;
import com.ftpupdater.admin.event.domain.EventHeader;
import com.ftpupdater.admin.event.domain.EventTarget;
import com.ftpupdater.admin.event.domain.EventTargetSettings;
import com.ftpupdater.admin.event.domain.EventTargetSettings.BodyType;
import com.ftpupdater.admin.event.domain.EventTargetSummary;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * [출력 어댑터] 보낼 곳과 헤더를 DB 에 넣고 읽습니다.
 * 비밀 헤더의 값은 읽지 않습니다. 암호화된 글자라도 이 서버 밖으로 나갈 일이 없게 SQL 에서부터 뺍니다.
 */
@Component
class EventTargetPersistenceAdapter implements EventTargetPort {

    private final JdbcTemplate jdbc;

    EventTargetPersistenceAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<EventTargetSummary> findSummaries(String afterName, int size) {
        String after = afterName == null ? "" : afterName; // 이름은 비어 있을 수 없어서 "" 다음은 처음부터
        return jdbc.query("SELECT t.*, " + EventRowPersistenceAdapter.COUNT_COLUMNS
                        + " FROM event_target t WHERE t.name > ? ORDER BY t.name LIMIT ?",
                (row, rowNumber) -> new EventTargetSummary(row.getLong("id"), row.getString("name"), row.getBoolean("enabled"),
                        row.getString("folder_path"), row.getBoolean("on_new"), row.getBoolean("on_overwrite"),
                        row.getBoolean("on_move"), row.getBoolean("on_delete"), row.getString("url"),
                        new EventCounts(row.getInt("waiting_count"), row.getInt("stopped_count"))),
                after, size);
    }

    @Override
    public Optional<EventTarget> find(long targetId) {
        return read("SELECT * FROM event_target WHERE id = ?", targetId);
    }

    /** FOR UPDATE 로 잠그면 안 됩니다. 새 이벤트를 넣는 올리기·삭제가 (외래 키 확인 때문에) 기다리게 됩니다. */
    @Override
    public Optional<EventTarget> lock(long targetId) {
        return read("SELECT * FROM event_target WHERE id = ? FOR NO KEY UPDATE", targetId);
    }

    private Optional<EventTarget> read(String sql, long targetId) {
        // 줄을 먼저 읽고(잠그고) 헤더를 나중에 읽어야, 다른 관리자가 막 저장한 헤더도 보입니다.
        List<EventTarget> found = jdbc.query(sql, (row, rowNumber) -> toTarget(row, findHeaders(targetId)), targetId);
        return found.stream().findFirst();
    }

    private List<EventHeader> findHeaders(long targetId) {
        return jdbc.query("SELECT name, CASE WHEN secret THEN NULL ELSE value END AS value, secret "
                        + "FROM event_target_header WHERE target_id = ? ORDER BY name",
                (row, rowNumber) -> new EventHeader(row.getString("name"), row.getString("value"), row.getBoolean("secret")),
                targetId);
    }

    /** 같은 이름이 있는지는 DB 의 UNIQUE 가 봅니다. */
    @Override
    public Optional<Long> insert(EventTargetSettings settings, Instant now) {
        Optional<Long> targetId = jdbc.queryForList("""
                INSERT INTO event_target (name, enabled, folder_path, on_new, on_overwrite, on_move, on_delete,
                                          http_method, url, body_type, body_template, max_concurrent, created_at, updated_at)
                VALUES (?, false, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (name) DO NOTHING RETURNING id
                """, Long.class, settings.name(), settings.folderPath(),
                settings.onNew(), settings.onOverwrite(), settings.onMove(), settings.onDelete(),
                settings.httpMethod(), settings.url(), settings.bodyType().name(), settings.bodyTemplate(),
                settings.maxConcurrent(), Timestamp.from(now), Timestamp.from(now)).stream().findFirst();
        targetId.ifPresent(id -> saveHeaders(id, settings.headers()));
        return targetId;
    }

    @Override
    public boolean update(long targetId, EventTargetSettings settings, Instant now) {
        try {
            jdbc.update("""
                    UPDATE event_target
                    SET name = ?, folder_path = ?, on_new = ?, on_overwrite = ?, on_move = ?, on_delete = ?,
                        http_method = ?, url = ?, body_type = ?, body_template = ?, max_concurrent = ?, updated_at = ?
                    WHERE id = ?
                    """, settings.name(), settings.folderPath(),
                    settings.onNew(), settings.onOverwrite(), settings.onMove(), settings.onDelete(),
                    settings.httpMethod(), settings.url(), settings.bodyType().name(), settings.bodyTemplate(),
                    settings.maxConcurrent(), Timestamp.from(now), targetId);
        } catch (DuplicateKeyException e) {
            return false;
        }
        deleteOtherHeaders(targetId, settings.headers());
        saveHeaders(targetId, settings.headers());
        return true;
    }

    @Override
    public void updateEnabled(long targetId, boolean enabled, Instant now) {
        jdbc.update("UPDATE event_target SET enabled = ?, updated_at = ? WHERE id = ?", enabled, Timestamp.from(now), targetId);
    }

    /** 새 설정에 없는 헤더를 지웁니다. */
    private void deleteOtherHeaders(long targetId, List<EventHeader> headers) {
        List<String> names = new ArrayList<>();
        for (EventHeader header : headers) {
            names.add(header.name());
        }
        jdbc.update("DELETE FROM event_target_header WHERE target_id = ? AND name <> ALL (?)",
                targetId, names.toArray(new String[0]));
    }

    private void saveHeaders(long targetId, List<EventHeader> headers) {
        for (EventHeader header : headers) {
            if (header.value() == null) {
                continue; // 저장된 비밀 값을 그대로 둠
            }
            jdbc.update("""
                    INSERT INTO event_target_header (target_id, name, value, secret) VALUES (?, ?, ?, ?)
                    ON CONFLICT (target_id, name) DO UPDATE SET value = excluded.value, secret = excluded.secret
                    """, targetId, header.name(), header.value(), header.secret());
        }
    }

    private static EventTarget toTarget(ResultSet row, List<EventHeader> headers) throws SQLException {
        EventTargetSettings settings = new EventTargetSettings(row.getString("name"), row.getString("folder_path"),
                row.getBoolean("on_new"), row.getBoolean("on_overwrite"), row.getBoolean("on_move"), row.getBoolean("on_delete"),
                row.getString("http_method"), row.getString("url"), BodyType.valueOf(row.getString("body_type")),
                row.getString("body_template"), row.getInt("max_concurrent"), headers);
        return new EventTarget(row.getLong("id"), row.getBoolean("enabled"), settings,
                row.getTimestamp("created_at").toInstant(), row.getTimestamp("updated_at").toInstant());
    }
}
