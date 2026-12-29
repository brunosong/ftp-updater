package com.ftpupdater.api;

import com.ftpupdater.api.record.FileAction;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.FileRecorder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 기록 표(file_record)와 보낸 이벤트 표(event_history)의 월 단위 파티션이 실제로 동작하는지 확인합니다. (도커 PostgreSQL 테스트 DB)
 */
@SpringBootTest
@ActiveProfiles("test")
class FileRecordPartitionTests {

    private static final DateTimeFormatter NAME_FORMAT = DateTimeFormatter.ofPattern("yyyy_MM");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private FileRecorder fileRecorder;

    private static String partitionName(String table, YearMonth month) {
        return table + "_" + month.format(NAME_FORMAT);
    }

    @ParameterizedTest
    @ValueSource(strings = {"file_record", "event_history"})
    void 서버가_켜지면_이번_달부터_3달_뒤까지_파티션이_만들어져_있다(String table) {
        List<String> partitions = jdbcTemplate.queryForList("""
                SELECT child.relname FROM pg_inherits
                JOIN pg_class parent ON pg_inherits.inhparent = parent.oid
                JOIN pg_class child  ON pg_inherits.inhrelid  = child.oid
                WHERE parent.relname = ?
                """, String.class, table);

        YearMonth thisMonth = YearMonth.now(ZoneOffset.UTC);
        assertThat(partitions).contains(
                partitionName(table, thisMonth),
                partitionName(table, thisMonth.plusMonths(1)),
                partitionName(table, thisMonth.plusMonths(2)),
                partitionName(table, thisMonth.plusMonths(3)),
                table + "_default");
    }

    @Test
    void 기록은_그_달_파티션에_들어가고_기본_파티션은_비어_있다() {
        FileRecord saved = fileRecorder.save(FileRecord.create("kim", "kim님", FileAction.NEW,
                "/파티션확인", "a.txt", 10, "127.0.0.1", "1.0", Instant.now()));

        String partition = jdbcTemplate.queryForObject(
                "SELECT tableoid::regclass::text FROM file_record WHERE id = ? AND folder_path = '/파티션확인'", String.class, saved.id());
        assertThat(partition).isEqualTo(partitionName("file_record", YearMonth.now(ZoneOffset.UTC)));

        Boolean defaultHasRows = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM file_record_default)", Boolean.class);
        assertThat(defaultHasRows).isFalse();
    }

    @Test
    void 기록_번호는_시퀀스로_겹치지_않게_매겨진다() {
        FileRecord first = fileRecorder.save(FileRecord.create("kim", "kim님", FileAction.DOWNLOAD,
                "/파티션확인", "b.txt", 1, "127.0.0.1", "1.0", Instant.now()));
        FileRecord second = fileRecorder.save(FileRecord.create("kim", "kim님", FileAction.DOWNLOAD,
                "/파티션확인", "b.txt", 1, "127.0.0.1", "1.0", Instant.now()));

        assertThat(second.id()).isGreaterThan(first.id());
    }
}
