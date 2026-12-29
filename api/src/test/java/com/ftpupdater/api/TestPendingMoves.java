package com.ftpupdater.api;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

/** 테스트 도우미: 20분 전에 lee 가 옮기기를 요청하고 끊긴 것처럼 "옮기는 중" 줄을 넣습니다. */
class TestPendingMoves {

    private TestPendingMoves() {
    }

    static void insert(JdbcTemplate jdbc, boolean isFolder, String folderPath, String name, String targetFolderPath) {
        // 올린 것이 옮기기 요청보다 먼저이도록 파일의 시각도 당김
        jdbc.update("UPDATE stored_file SET modified_at = now() - interval '1 hour' WHERE folder_path LIKE ?", folderPath + "%");
        jdbc.update("INSERT INTO pending_move (move_id, username, display_name, is_folder, folder_path, name,"
                        + " target_folder_path, file_size, requested_at)"
                        + " VALUES (?, 'lee', 'lee님', ?, ?, ?, ?, 1, now() - interval '20 minutes')",
                UUID.randomUUID().toString(), isFolder, folderPath, name, targetFolderPath);
    }
}
