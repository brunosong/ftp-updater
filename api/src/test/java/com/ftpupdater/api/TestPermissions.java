package com.ftpupdater.api;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 테스트용 폴더 권한. 허용하지 않은 폴더는 막히므로, 권한이 주제가 아닌 테스트는 먼저 모든 폴더를 허용하고 시작합니다.
 */
final class TestPermissions {

    private TestPermissions() {
    }

    /** 이 사람들에게 모든 폴더에서 모든 일을 허용합니다. */
    static void allowEverything(JdbcTemplate jdbc, String... usernames) {
        for (String username : usernames) {
            allow(jdbc, username, "/", true, true);
        }
    }

    /** 이 사람만 있는 그룹과 그 그룹만 가진 권한을 만들어 폴더 하나를 허용합니다. 이미 허용했으면 새 값으로 바꿉니다. */
    static void allow(JdbcTemplate jdbc, String username, String folderPath, boolean canUpload, boolean canChange) {
        jdbc.update("INSERT INTO app_user (username, password_hash, display_name, enabled, admin, created_at) "
                + "VALUES (?, 'hash', ?, true, false, now()) ON CONFLICT DO NOTHING", username, username + "님");
        jdbc.update("INSERT INTO user_group (name, created_at) VALUES (?, now()) ON CONFLICT DO NOTHING", "test-" + username);
        long groupId = jdbc.queryForObject("SELECT id FROM user_group WHERE name = ?", Long.class, "test-" + username);
        jdbc.update("INSERT INTO user_group_member (group_id, username) VALUES (?, ?) ON CONFLICT DO NOTHING", groupId, username);
        jdbc.update("INSERT INTO permission (name, created_at, allow_normal, allow_transcoding) VALUES (?, now(), true, true) "
                + "ON CONFLICT DO NOTHING", "test-" + username);
        long permissionId = jdbc.queryForObject("SELECT id FROM permission WHERE name = ?", Long.class, "test-" + username);
        jdbc.update("INSERT INTO user_group_permission (group_id, permission_id) VALUES (?, ?) ON CONFLICT DO NOTHING", groupId, permissionId);
        jdbc.update("INSERT INTO permission_folder (permission_id, folder_path, can_upload, can_change) VALUES (?, ?, ?, ?) "
                + "ON CONFLICT (permission_id, folder_path) DO UPDATE SET can_upload = excluded.can_upload, can_change = excluded.can_change",
                permissionId, folderPath, canUpload, canChange);
    }

    /** 이 사람이 올릴 때 쓸 수 있는 접속을 정합니다. (allow 를 먼저 부른 뒤에) */
    static void allowUploadModes(JdbcTemplate jdbc, String username, boolean allowNormal, boolean allowTranscoding) {
        jdbc.update("UPDATE permission SET allow_normal = ?, allow_transcoding = ? WHERE name = ?",
                allowNormal, allowTranscoding, "test-" + username);
    }

    /** 이 사람에게 허용한 폴더를 모두 뺍니다. */
    static void removeAll(JdbcTemplate jdbc, String username) {
        jdbc.update("DELETE FROM permission_folder WHERE permission_id IN "
                + "(SELECT id FROM permission WHERE name = ?)", "test-" + username);
    }
}
