package com.ftpupdater.admin.permission.adapter.out.persistence;

import com.ftpupdater.admin.permission.application.port.out.PermissionGroupPort;
import com.ftpupdater.admin.permission.domain.GroupFolder;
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
 * [출력 어댑터] 그룹·사람·폴더를 DB 에 넣고 읽습니다.
 * "없을 때만 넣기", "잠그고 읽기"처럼 정해진 SQL 이 대부분이라 JPA 엔티티 대신 SQL 을 바로 씁니다.
 */
@Component
class PermissionGroupPersistenceAdapter implements PermissionGroupPort {

    private static final RowMapper<PermissionGroup> GROUP = (row, rowNumber) ->
            new PermissionGroup(row.getLong("id"), row.getString("name"), row.getTimestamp("created_at").toInstant(),
                    row.getBoolean("allow_normal"), row.getBoolean("allow_transcoding"));

    private static final RowMapper<GroupMember> MEMBER = (row, rowNumber) ->
            new GroupMember(row.getString("username"), row.getString("display_name"), row.getBoolean("enabled"));

    private static final RowMapper<GroupFolder> FOLDER = (row, rowNumber) ->
            new GroupFolder(row.getString("folder_path"), row.getBoolean("can_upload"), row.getBoolean("can_change"),
                    row.getBoolean("folder_exists"));

    /** 폴더가 파일 목록에 정말 있는지도 함께 봅니다. (stored_folder.path 의 UNIQUE 인덱스. 맨 위 "/" 는 표에 없지만 언제나 있음) */
    private static final String SELECT_FOLDER = """
            SELECT p.folder_path, p.can_upload, p.can_change,
                   (p.folder_path = '/' OR EXISTS (SELECT 1 FROM stored_folder f WHERE f.path = p.folder_path)) AS folder_exists
            FROM folder_permission p
            WHERE p.group_id = ?
            """;

    private final JdbcTemplate jdbc;

    PermissionGroupPersistenceAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ───────── 그룹 ─────────

    @Override
    public Optional<PermissionGroup> insertGroup(String name, Instant createdAt) {
        return jdbc.query("INSERT INTO user_group (name, created_at, allow_normal, allow_transcoding) VALUES (?, ?, true, false) "
                + "ON CONFLICT (name) DO NOTHING RETURNING *", GROUP, name, Timestamp.from(createdAt)).stream().findFirst();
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

    /** 허용한 폴더는 외래 키(ON DELETE CASCADE)로 함께 지워집니다. */
    @Override
    public void deleteGroup(long groupId) {
        jdbc.update("DELETE FROM user_group WHERE id = ?", groupId);
    }

    @Override
    public void saveUploadModes(long groupId, boolean allowNormal, boolean allowTranscoding) {
        jdbc.update("UPDATE user_group SET allow_normal = ?, allow_transcoding = ? WHERE id = ?",
                allowNormal, allowTranscoding, groupId);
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

    // ───────── 폴더 ─────────

    @Override
    public Optional<GroupFolder> findFolder(long groupId, String folderPath) {
        return jdbc.query(SELECT_FOLDER + " AND p.folder_path = ?", FOLDER, groupId, folderPath).stream().findFirst();
    }

    @Override
    public void saveFolder(long groupId, String folderPath, boolean canUpload, boolean canChange) {
        jdbc.update("""
                INSERT INTO folder_permission (group_id, folder_path, can_upload, can_change) VALUES (?, ?, ?, ?)
                ON CONFLICT (group_id, folder_path)
                DO UPDATE SET can_upload = excluded.can_upload, can_change = excluded.can_change
                """, groupId, folderPath, canUpload, canChange);
    }

    @Override
    public boolean deleteFolder(long groupId, String folderPath) {
        return jdbc.update("DELETE FROM folder_permission WHERE group_id = ? AND folder_path = ?", groupId, folderPath) == 1;
    }

    @Override
    public List<GroupFolder> findFolders(long groupId, String afterPath, int size) {
        String after = afterPath == null ? "" : afterPath;
        return jdbc.query(SELECT_FOLDER + " AND p.folder_path > ? ORDER BY p.folder_path LIMIT ?",
                FOLDER, groupId, after, size);
    }
}
