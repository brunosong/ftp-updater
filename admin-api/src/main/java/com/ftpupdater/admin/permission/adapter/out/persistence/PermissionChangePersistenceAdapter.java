package com.ftpupdater.admin.permission.adapter.out.persistence;

import com.ftpupdater.admin.permission.application.port.out.PermissionChangePort;
import com.ftpupdater.admin.permission.domain.PermissionChange;
import com.ftpupdater.admin.permission.domain.PermissionChangeAction;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.util.List;

/**
 * [출력 어댑터] 권한 변경 기록을 DB 에 남기고 읽습니다. 고치거나 지우는 SQL 은 두지 않습니다.
 */
@Component
class PermissionChangePersistenceAdapter implements PermissionChangePort {

    private static final RowMapper<PermissionChange> CHANGE = (row, rowNumber) -> new PermissionChange(
            row.getLong("id"), row.getTimestamp("changed_at").toInstant(),
            row.getString("changed_by_username"), row.getString("changed_by_name"), row.getString("client_ip"),
            PermissionChangeAction.valueOf(row.getString("action")), row.getLong("group_id"), row.getString("group_name"),
            row.getString("target_username"), row.getString("folder_path"),
            row.getObject("can_upload", Boolean.class), row.getObject("can_change", Boolean.class),
            row.getObject("allow_normal", Boolean.class), row.getObject("allow_transcoding", Boolean.class));

    private final JdbcTemplate jdbc;

    PermissionChangePersistenceAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(PermissionChange change) {
        jdbc.update("""
                INSERT INTO permission_change_record (changed_at, changed_by_username, changed_by_name, client_ip, action,
                                                      group_id, group_name, target_username, folder_path, can_upload, can_change,
                                                      allow_normal, allow_transcoding)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, Timestamp.from(change.changedAt()), change.changedByUsername(), change.changedByName(),
                change.clientIp(), change.action().name(), change.groupId(), change.groupName(),
                change.targetUsername(), change.folderPath(), change.canUpload(), change.canChange(),
                change.allowNormal(), change.allowTranscoding());
    }

    @Override
    public List<PermissionChange> find(Long groupId, Long beforeId, int size) {
        long before = beforeId == null ? Long.MAX_VALUE : beforeId;
        if (groupId == null) {
            return jdbc.query("SELECT * FROM permission_change_record WHERE id < ? ORDER BY id DESC LIMIT ?",
                    CHANGE, before, size);
        }
        return jdbc.query("SELECT * FROM permission_change_record WHERE group_id = ? AND id < ? ORDER BY id DESC LIMIT ?",
                CHANGE, groupId, before, size);
    }
}
