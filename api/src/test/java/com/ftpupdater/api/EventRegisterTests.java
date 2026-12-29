package com.ftpupdater.api;

import com.ftpupdater.api.record.FileAction;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.FileRecorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * 기록을 남길 때 보낼 이벤트도 함께 등록되는지 확인합니다. (도커 PostgreSQL 테스트 DB)
 * 확인하는 것: 알려야 할 곳에만 등록되나, 기록과 이벤트 중 하나만 남는 일이 없나.
 */
@SpringBootTest
@ActiveProfiles("test")
class EventRegisterTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private FileRecorder fileRecorder;

    private String folder; // 테스트마다 다른 폴더

    @BeforeEach
    void setUp() {
        folder = "/이벤트-" + UUID.randomUUID().toString().substring(0, 8);
    }

    /** 다른 테스트의 기록에 이벤트가 붙지 않게 치웁니다. */
    @AfterEach
    void removeTargets() {
        jdbc.update("DELETE FROM event_waiting");
        jdbc.update("DELETE FROM event_target");
    }

    @Test
    void 고른_작업과_폴더에_맞는_곳에만_등록한다() {
        addTarget("신규와 삭제", folder, "true, false, false, true");
        addTarget("이동", folder, "false, false, true, false");

        fileRecorder.save(record(FileAction.NEW, folder + "/하위", "새것.mp4"));
        fileRecorder.save(record(FileAction.OVERWRITE, folder, "덮어씀.mp4"));
        fileRecorder.save(record(FileAction.DOWNLOAD, folder, "받음.mp4"));
        fileRecorder.save(record(FileAction.DELETE, folder, "지움.mp4"));
        fileRecorder.save(record(FileAction.NEW, folder + "아님", "이름만 비슷한 폴더.mp4"));
        fileRecorder.saveAll(List.of(
                move(folder, "/다른곳", "나감.mp4"),
                move("/다른곳", folder + "/하위", "들어옴.mp4"),
                move("/다른곳", "/또다른곳", "상관없음.mp4")));

        assertThat(jdbc.queryForList("SELECT t.name || ': ' || w.file_name FROM event_waiting w"
                + " JOIN event_target t ON t.id = w.target_id ORDER BY w.id", String.class))
                .containsExactly("신규와 삭제: 새것.mp4", "신규와 삭제: 지움.mp4", "이동: 나감.mp4", "이동: 들어옴.mp4");
    }

    @Test
    void 이벤트를_등록하지_못하면_기록도_남지_않는다() {
        addTarget("전부", folder, "true, true, true, true");
        jdbc.execute("ALTER TABLE event_waiting ADD CONSTRAINT ck_test_block CHECK (file_name <> '막힘.mp4') NOT VALID");
        try {
            assertThat(catchThrowable(() -> fileRecorder.saveAll(List.of(
                    move(folder, folder + "/b", "1.mp4"), move(folder, folder + "/b", "막힘.mp4"))))).isNotNull();
        } finally {
            jdbc.execute("ALTER TABLE event_waiting DROP CONSTRAINT ck_test_block");
        }

        assertThat(jdbc.queryForObject("SELECT count(*) FROM file_record WHERE folder_path = ?",
                Integer.class, folder + "/b")).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM event_waiting", Integer.class)).isZero();
    }

    /** @param actions "신규, 덮어쓰기, 이동, 삭제" 를 보낼지 */
    private void addTarget(String name, String folderPath, String actions) {
        jdbc.update("INSERT INTO event_target (name, enabled, folder_path, on_new, on_overwrite, on_move, on_delete,"
                + " http_method, url, body_type, created_at, updated_at)"
                + " VALUES (?, true, ?, " + actions + ", 'POST', 'http://127.0.0.1:1/', 'NONE', now(), now())", name, folderPath);
    }

    private static FileRecord record(FileAction action, String folderPath, String fileName) {
        return FileRecord.create("kim", "kim님", action, folderPath, fileName, 10, "127.0.0.1", "1.0", Instant.now());
    }

    private static FileRecord move(String fromFolderPath, String folderPath, String fileName) {
        return FileRecord.createMove("kim", "kim님", fromFolderPath, folderPath, fileName, 10,
                "127.0.0.1", "1.0", Instant.now(), UUID.randomUUID().toString());
    }
}
