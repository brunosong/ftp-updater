package com.ftpupdater.api.event.adapter.out.persistence;

import com.ftpupdater.api.event.application.port.out.LoadEventTargetPort;
import com.ftpupdater.api.event.application.port.out.SaveEventPort;
import com.ftpupdater.api.event.domain.EventTarget;
import com.ftpupdater.api.event.domain.NewEvent;
import com.ftpupdater.api.event.domain.SendTarget;
import com.ftpupdater.api.record.FileRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

/**
 * [출력 어댑터] 이벤트 표를 SQL 로 읽고 씁니다. 표는 Flyway 의 V17__create_event_tables.sql 이 만듭니다.
 *
 * JPA 가 아니라 SQL 을 직접 쓰는 이유: 폴더를 옮기면 이벤트가 한꺼번에 수천 줄 생겨서, 여러 줄을 묶어 넣습니다.
 * JPA 와 같은 트랜잭션(같은 DB 접속)을 쓰므로 기록이 취소되면 이벤트도 취소됩니다.
 */
@Component
class EventPersistenceAdapter implements LoadEventTargetPort, SaveEventPort {

    /** 한 번에 묶어서 보낼 줄 수 */
    private static final int BATCH_SIZE = 1000;

    private static final String INSERT_EVENT = """
            INSERT INTO event_waiting (event_id, target_id, record_id, action, folder_path, from_folder_path,
                                       file_name, file_size, username, display_name, recorded_at,
                                       status, next_attempt_at, attempt_count)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'WAITING', ?, 0)
            """;

    private final JdbcTemplate jdbcTemplate;

    EventPersistenceAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<EventTarget> findAll() {
        return jdbcTemplate.query(
                "SELECT id, folder_path, on_new, on_overwrite, on_move, on_delete FROM event_target ORDER BY id",
                (row, rowNumber) -> new EventTarget(row.getLong("id"), row.getString("folder_path"),
                        row.getBoolean("on_new"), row.getBoolean("on_overwrite"),
                        row.getBoolean("on_move"), row.getBoolean("on_delete")));
    }

    @Override
    public List<Long> findEnabledIds() {
        return jdbcTemplate.queryForList("SELECT id FROM event_target WHERE enabled ORDER BY id", Long.class);
    }

    @Override
    public Optional<SendTarget> findSendTarget(long targetId) {
        List<SendTarget.Header> headers = jdbcTemplate.query(
                "SELECT name, value, secret FROM event_target_header WHERE target_id = ? ORDER BY name",
                (row, rowNumber) -> new SendTarget.Header(row.getString("name"), row.getString("value"), row.getBoolean("secret")),
                targetId);
        List<SendTarget> found = jdbcTemplate.query(
                "SELECT id, name, http_method, url, body_type, body_template FROM event_target WHERE id = ?",
                (row, rowNumber) -> new SendTarget(row.getLong("id"), row.getString("name"), row.getString("http_method"),
                        row.getString("url"), SendTarget.BodyType.valueOf(row.getString("body_type")),
                        row.getString("body_template"), headers),
                targetId);
        return found.stream().findFirst();
    }

    @Override
    public void saveAll(List<NewEvent> events) {
        Instant now = Instant.now();
        jdbcTemplate.batchUpdate(INSERT_EVENT, events, BATCH_SIZE, (statement, event) -> fill(statement, event, now));
    }

    private static void fill(PreparedStatement statement, NewEvent event, Instant now) throws SQLException {
        FileRecord record = event.record();
        statement.setString(1, event.eventId());
        statement.setLong(2, event.targetId());
        statement.setLong(3, record.id());
        statement.setString(4, record.action().name());
        statement.setString(5, record.folderPath());
        statement.setString(6, record.fromFolderPath());
        statement.setString(7, record.fileName());
        statement.setLong(8, record.fileSize());
        statement.setString(9, record.username());
        statement.setString(10, record.displayName());
        statement.setObject(11, toUtc(record.recordedAt()));
        statement.setObject(12, toUtc(now)); // 바로 보내도 됨
    }

    private static OffsetDateTime toUtc(Instant time) {
        return time.atOffset(ZoneOffset.UTC);
    }
}
