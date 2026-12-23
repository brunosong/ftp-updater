package com.ftpupdater.api.permission.adapter.out.persistence;

import com.ftpupdater.api.permission.AllowedFolder;
import com.ftpupdater.api.permission.application.port.out.LoadAllowedFoldersPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * [출력 어댑터] 허용된 폴더를 DB 에서 읽습니다.
 * 읽기만 하고 표 네 개를 이어야 해서, JPA 엔티티 대신 SQL 을 바로 씁니다.
 * username 인덱스 → 그 사람의 그룹 몇 개 → 그룹이 가진 권한 → 권한의 폴더 몇 줄만 읽어서 파일이 아무리 많아도 느려지지 않습니다.
 */
@Component
class AllowedFoldersReader implements LoadAllowedFoldersPort {

    private static final String FIND_BY_USERNAME = """
            SELECT f.folder_path, f.can_upload, f.can_change, p.allow_normal, p.allow_transcoding
            FROM user_group_member m
            JOIN user_group_permission gp ON gp.group_id = m.group_id
            JOIN permission p ON p.id = gp.permission_id
            JOIN permission_folder f ON f.permission_id = p.id
            WHERE m.username = ?
            """;

    private final JdbcTemplate jdbc;

    AllowedFoldersReader(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<AllowedFolder> findByUsername(String username) {
        return jdbc.query(FIND_BY_USERNAME,
                (row, rowNumber) -> new AllowedFolder(row.getString("folder_path"),
                        row.getBoolean("can_upload"), row.getBoolean("can_change"),
                        row.getBoolean("allow_normal"), row.getBoolean("allow_transcoding")),
                username);
    }
}
