package com.ftpupdater.admin.permission.adapter.out.persistence;

import com.ftpupdater.admin.permission.application.port.out.PermissionChangePort;
import com.ftpupdater.admin.permission.domain.PermissionChange;
import com.ftpupdater.admin.permission.domain.PermissionChangeAction;
import com.ftpupdater.admin.permission.domain.PermissionChangeKind;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * [출력 어댑터] 권한 변경 기록을 DB 에 남기고 읽습니다. 고치거나 지우는 SQL 은 두지 않습니다.
 */
@Component
class PermissionChangePersistenceAdapter implements PermissionChangePort {

    private static final RowMapper<PermissionChange> CHANGE = (row, rowNumber) -> new PermissionChange(
            row.getLong("id"), row.getTimestamp("changed_at").toInstant(),
            row.getString("changed_by_username"), row.getString("changed_by_name"), row.getString("client_ip"),
            PermissionChangeAction.valueOf(row.getString("action")), 
            row.getObject("group_id", Long.class), row.getString("group_name"),
            row.getObject("permission_id", Long.class), row.getString("permission_name"),
            row.getString("target_username"), row.getString("folder_path"),
            row.getObject("can_upload", Boolean.class), row.getObject("can_change", Boolean.class),
            row.getObject("allow_normal", Boolean.class), row.getObject("allow_transcoding", Boolean.class),
            row.getString("new_name"));

    // 종류마다 다른 조건. 인덱스(V12)의 조건과 글자까지 같아야 인덱스를 탑니다. 그래서 물음표로 넣지 않고 그대로 적습니다.
    // 새 작업(PermissionChangeAction)을 더하면 아래에 넣어야 화면에 보입니다.
    private static final String GROUP_ACTIONS =
            "action IN ('CREATE_GROUP', 'RENAME_GROUP', 'DELETE_GROUP', 'ADD_MEMBER', 'REMOVE_MEMBER', "
            + "'GRANT_PERMISSION', 'REVOKE_PERMISSION')";
    private static final String FOLDER_ACTIONS =
            "action IN ('CREATE_PERMISSION', 'RENAME_PERMISSION', 'DELETE_PERMISSION', "
            + "'ALLOW_FOLDER', 'CHANGE_FOLDER', 'DISALLOW_FOLDER', 'CHANGE_UPLOAD_MODE', "
            + "'GRANT_PERMISSION', 'REVOKE_PERMISSION')";

    private final JdbcTemplate jdbc;

    PermissionChangePersistenceAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(PermissionChange change) {
        jdbc.update("""
                INSERT INTO permission_change_record (changed_at, changed_by_username, changed_by_name, client_ip, action,
                                                      group_id, group_name, permission_id, permission_name,
                                                      target_username, folder_path, can_upload, can_change,
                                                      allow_normal, allow_transcoding, new_name)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, Timestamp.from(change.changedAt()), change.changedByUsername(), change.changedByName(),
                change.clientIp(), change.action().name(), change.groupId(), change.groupName(),
                change.permissionId(), change.permissionName(),
                change.targetUsername(), change.folderPath(), change.canUpload(), change.canChange(),
                change.allowNormal(), change.allowTranscoding(), change.newName());
    }

    @Override
    public List<PermissionChange> find(PermissionChangeKind kind, Long groupId, Long permissionId, Long beforeId, int size) {
        StringBuilder sql = new StringBuilder("SELECT * FROM permission_change_record WHERE id < ?");
        List<Object> values = new ArrayList<>();
        values.add(beforeId == null ? Long.MAX_VALUE : beforeId);

        if (kind == PermissionChangeKind.GROUP) {
            sql.append(" AND ").append(GROUP_ACTIONS);
        }
        if (kind == PermissionChangeKind.FOLDER) {
            sql.append(" AND ").append(FOLDER_ACTIONS);
        }
        if (groupId != null) {
            sql.append(" AND group_id = ?");
            values.add(groupId);
        }
        if (permissionId != null) {
            sql.append(" AND permission_id = ?");
            values.add(permissionId);
        }
        sql.append(" ORDER BY id DESC LIMIT ?");
        values.add(size);
        return jdbc.query(sql.toString(), CHANGE, values.toArray());
    }
}
