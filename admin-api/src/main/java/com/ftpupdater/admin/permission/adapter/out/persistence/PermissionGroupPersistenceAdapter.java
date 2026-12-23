package com.ftpupdater.admin.permission.adapter.out.persistence;

import com.ftpupdater.admin.permission.application.port.out.PermissionGroupPort;
import com.ftpupdater.admin.permission.domain.FolderPermission;
import com.ftpupdater.admin.permission.domain.GroupMember;
import com.ftpupdater.admin.permission.domain.PermissionGroup;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * [출력 어댑터] 그룹, 그룹의 사람, 그룹이 가진 권한을 DB 에 넣고 읽습니다.
 * "없을 때만 넣기", "잠그고 읽기"처럼 정해진 SQL 이 대부분이라 JPA 엔티티 대신 SQL 을 바로 씁니다.
 */
@Component
class PermissionGroupPersistenceAdapter implements PermissionGroupPort {

    private static final RowMapper<PermissionGroup> GROUP = (row, rowNumber) ->
            new PermissionGroup(row.getLong("id"), row.getString("name"), row.getTimestamp("created_at").toInstant());

    private static final RowMapper<GroupMember> MEMBER = (row, rowNumber) ->
            new GroupMember(row.getString("username"), row.getString("display_name"), row.getBoolean("enabled"));

    private final JdbcTemplate jdbc;

    PermissionGroupPersistenceAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ───────── 그룹 ─────────

    @Override
    public Optional<PermissionGroup> insertGroup(String name, Instant createdAt) {
        return jdbc.query("INSERT INTO user_group (name, created_at) VALUES (?, ?) "
                + "ON CONFLICT (name) DO NOTHING RETURNING *", GROUP, name, Timestamp.from(createdAt)).stream().findFirst();
    }

    @Override
    public Optional<PermissionGroup> findGroup(long groupId) {
        return jdbc.query("SELECT * FROM user_group WHERE id = ?", GROUP, groupId).stream().findFirst();
    }

    @Override
    public Optional<PermissionGroup> lockGroup(long groupId) {
        return jdbc.query("SELECT * FROM user_group WHERE id = ? FOR UPDATE", GROUP, groupId)
                .stream().findFirst();
    }

    /** 같은 이름이 있는지는 DB 의 UNIQUE 가 봅니다. 먼저 찾아보고 바꾸면 그 사이에 다른 관리자가 같은 이름을 만들 수 있습니다. */
    @Override
    public boolean renameGroup(long groupId, String newName) {
        try {
            jdbc.update("UPDATE user_group SET name = ? WHERE id = ?", newName, groupId);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    /** 권한과 이어진 줄은 외래 키(ON DELETE CASCADE)로 함께 지워집니다. 권한 자체는 그대로 남습니다. */
    @Override
    public void deleteGroup(long groupId) {
        jdbc.update("DELETE FROM user_group WHERE id = ?", groupId);
    }

    @Override
    public List<PermissionGroup> findGroups(String afterName, int size) {
        String after = afterName == null ? "" : afterName; // 이름은 비어 있을 수 없어서 "" 다음은 처음부터
        return jdbc.query("SELECT * FROM user_group WHERE name > ? ORDER BY name LIMIT ?",
                GROUP, after, size);
    }

    /** 이 사람의 그룹만 찾아서(username 인덱스) 정렬합니다. 한 사람이 속한 그룹은 많아야 수십 개입니다. */
    @Override
    public List<PermissionGroup> findGroupsOfUser(String username, String afterName, int size) {
        String after = afterName == null ? "" : afterName;
        return jdbc.query("""
                SELECT g.*
                FROM user_group_member m JOIN user_group g ON g.id = m.group_id
                WHERE m.username = ? AND g.name > ?
                ORDER BY g.name LIMIT ?
                """, GROUP, username, after, size);
    }

    // ───────── 사람 ─────────

    @Override
    public boolean hasMembers(long groupId) {
        return jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM user_group_member WHERE group_id = ?)",
                Boolean.class, groupId);
    }

    @Override
    public boolean userExists(String username) {
        return jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM app_user WHERE username = ?)", Boolean.class, username);
    }

    @Override
    public boolean insertMember(long groupId, String username) {
        return jdbc.update("INSERT INTO user_group_member (group_id, username) VALUES (?, ?) ON CONFLICT DO NOTHING",
                groupId, username) == 1;
    }

    @Override
    public boolean deleteMember(long groupId, String username) {
        return jdbc.update("DELETE FROM user_group_member WHERE group_id = ? AND username = ?", groupId, username) == 1;
    }

    @Override
    public List<GroupMember> findMembers(long groupId, String afterUsername, int size) {
        String after = afterUsername == null ? "" : afterUsername;
        return jdbc.query("""
                SELECT u.username, u.display_name, u.enabled
                FROM user_group_member m JOIN app_user u ON u.username = m.username
                WHERE m.group_id = ? AND m.username > ?
                ORDER BY m.username LIMIT ?
                """, MEMBER, groupId, after, size);
    }

    // ───────── 그룹이 가진 권한 ─────────

    @Override
    public boolean insertGrant(long groupId, long permissionId) {
        return jdbc.update("INSERT INTO user_group_permission (group_id, permission_id) VALUES (?, ?) ON CONFLICT DO NOTHING",
                groupId, permissionId) == 1;
    }

    @Override
    public boolean deleteGrant(long groupId, long permissionId) {
        return jdbc.update("DELETE FROM user_group_permission WHERE group_id = ? AND permission_id = ?",
                groupId, permissionId) == 1;
    }

    @Override
    public boolean hasGroupsWith(long permissionId) {
        return jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM user_group_permission WHERE permission_id = ?)",
                Boolean.class, permissionId);
    }

    @Override
    public List<FolderPermission> findPermissionsOfGroup(long groupId, String afterName, int size) {
        String after = afterName == null ? "" : afterName;
        return jdbc.query("""
                SELECT p.*
                FROM user_group_permission gp JOIN permission p ON p.id = gp.permission_id
                WHERE gp.group_id = ? AND p.name > ?
                ORDER BY p.name LIMIT ?
                """, FolderPermissionPersistenceAdapter.PERMISSION, groupId, after, size);
    }

    @Override
    public List<PermissionGroup> findGroupsWith(long permissionId, String afterName, int size) {
        String after = afterName == null ? "" : afterName;
        return jdbc.query("""
                SELECT g.*
                FROM user_group_permission gp JOIN user_group g ON g.id = gp.group_id
                WHERE gp.permission_id = ? AND g.name > ?
                ORDER BY g.name LIMIT ?
                """, GROUP, permissionId, after, size);
    }
}
