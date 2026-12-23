package com.ftpupdater.admin.permission.adapter.out.persistence;

import com.ftpupdater.admin.permission.application.port.out.FolderPermissionPort;
import com.ftpupdater.admin.permission.domain.FolderPermission;
import com.ftpupdater.admin.permission.domain.PermissionFolder;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * [출력 어댑터] 폴더 권한과 거기에 든 폴더를 DB 에 넣고 읽습니다. (SQL 을 바로 쓰는 이유는 PermissionGroupPersistenceAdapter 와 같음)
 */
@Component
class FolderPermissionPersistenceAdapter implements FolderPermissionPort {

    static final RowMapper<FolderPermission> PERMISSION = (row, rowNumber) ->
            new FolderPermission(row.getLong("id"), row.getString("name"), row.getTimestamp("created_at").toInstant(),
                    row.getBoolean("allow_normal"), row.getBoolean("allow_transcoding"));

    private static final RowMapper<PermissionFolder> FOLDER = (row, rowNumber) ->
            new PermissionFolder(row.getString("folder_path"), row.getBoolean("can_upload"), row.getBoolean("can_change"),
                    row.getBoolean("folder_exists"));

    /** 폴더가 파일 목록에 정말 있는지도 함께 봅니다. (stored_folder.path 의 UNIQUE 인덱스. 맨 위 "/" 는 표에 없지만 언제나 있음) */
    private static final String SELECT_FOLDER = """
            SELECT p.folder_path, p.can_upload, p.can_change,
                   (p.folder_path = '/' OR EXISTS (SELECT 1 FROM stored_folder f WHERE f.path = p.folder_path)) AS folder_exists
            FROM permission_folder p
            WHERE p.permission_id = ?
            """;

    private final JdbcTemplate jdbc;

    FolderPermissionPersistenceAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ───────── 권한 ─────────

    @Override
    public Optional<FolderPermission> insertPermission(String name, Instant createdAt) {
        return jdbc.query("INSERT INTO permission (name, created_at, allow_normal, allow_transcoding) VALUES (?, ?, true, false) "
                + "ON CONFLICT (name) DO NOTHING RETURNING *", PERMISSION, name, Timestamp.from(createdAt)).stream().findFirst();
    }

    @Override
    public Optional<FolderPermission> findPermission(long permissionId) {
        return jdbc.query("SELECT * FROM permission WHERE id = ?", PERMISSION, permissionId).stream().findFirst();
    }

    @Override
    public Optional<FolderPermission> lockPermission(long permissionId) {
        return jdbc.query("SELECT * FROM permission WHERE id = ? FOR UPDATE", PERMISSION, permissionId).stream().findFirst();
    }

    /** 같은 이름이 있는지는 DB 의 UNIQUE 가 봅니다. (먼저 찾아보고 바꾸면 그 사이에 다른 관리자가 같은 이름을 만들 수 있음) */
    @Override
    public boolean renamePermission(long permissionId, String newName) {
        try {
            jdbc.update("UPDATE permission SET name = ? WHERE id = ?", newName, permissionId);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    /** 권한에 든 폴더 줄은 외래 키(ON DELETE CASCADE)로 함께 지워집니다. 저장소의 폴더와는 상관없습니다. */
    @Override
    public void deletePermission(long permissionId) {
        jdbc.update("DELETE FROM permission WHERE id = ?", permissionId);
    }

    @Override
    public void saveUploadModes(long permissionId, boolean allowNormal, boolean allowTranscoding) {
        jdbc.update("UPDATE permission SET allow_normal = ?, allow_transcoding = ? WHERE id = ?",
                allowNormal, allowTranscoding, permissionId);
    }

    @Override
    public List<FolderPermission> findPermissions(String afterName, int size) {
        String after = afterName == null ? "" : afterName; // 이름은 비어 있을 수 없어서 "" 다음은 처음부터
        return jdbc.query("SELECT * FROM permission WHERE name > ? ORDER BY name LIMIT ?", PERMISSION, after, size);
    }

    // ───────── 권한에 든 폴더 ─────────

    @Override
    public Optional<PermissionFolder> findFolder(long permissionId, String folderPath) {
        return jdbc.query(SELECT_FOLDER + " AND p.folder_path = ?", FOLDER, permissionId, folderPath).stream().findFirst();
    }

    @Override
    public void saveFolder(long permissionId, String folderPath, boolean canUpload, boolean canChange) {
        jdbc.update("""
                INSERT INTO permission_folder (permission_id, folder_path, can_upload, can_change) VALUES (?, ?, ?, ?)
                ON CONFLICT (permission_id, folder_path)
                DO UPDATE SET can_upload = excluded.can_upload, can_change = excluded.can_change
                """, permissionId, folderPath, canUpload, canChange);
    }

    @Override
    public boolean deleteFolder(long permissionId, String folderPath) {
        return jdbc.update("DELETE FROM permission_folder WHERE permission_id = ? AND folder_path = ?", permissionId, folderPath) == 1;
    }

    @Override
    public List<PermissionFolder> findFolders(long permissionId, String afterPath, int size) {
        String after = afterPath == null ? "" : afterPath;
        return jdbc.query(SELECT_FOLDER + " AND p.folder_path > ? ORDER BY p.folder_path LIMIT ?",
                FOLDER, permissionId, after, size);
    }

    /** (parent_path, name) 인덱스로 한 폴더의 바로 아래를 이름순으로 size 개만 읽습니다. 하위 폴더가 아무리 많아도 같습니다. */
    @Override
    public List<String> findChildFolders(String parentPath, String afterPath, int size) {
        String afterName = "";
        if (afterPath != null) {
            afterName = afterPath.substring(afterPath.lastIndexOf('/') + 1); // "/images/banner" → "banner"
        }
        return jdbc.queryForList("SELECT path FROM stored_folder WHERE parent_path = ? AND name > ? ORDER BY name LIMIT ?",
                String.class, parentPath, afterName, size);
    }
}
