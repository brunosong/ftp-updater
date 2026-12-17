package com.ftpupdater.api.upload.adapter.out.persistence;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 기록 표(file_record)의 달 파티션을 미리 만듭니다.
 *
 * 기록 표는 달마다 나뉘어 있습니다. (db/migration/V1__create_tables.sql)
 *   file_record_2026_12 : 2026-12-01 00:00 ~ 2027-01-01 00:00 (한국 시간)
 *   file_record_2027_01 : ...
 * 그 달 파티션이 없으면 기록이 "기본 파티션(file_record_default)"으로 들어가고,
 * 그러면 나중에 그 달 파티션을 만들 수 없게 됩니다. 그래서 이번 달부터 앞으로 3달 치를 미리 만들어 둡니다.
 *
 * 언제 도나:
 *   - 서버가 켜질 때 한 번
 *   - 매일 새벽 3시 (한국 시간)
 * 이미 있는 파티션은 건너뜁니다. (CREATE TABLE IF NOT EXISTS) 서버가 여러 대여도 괜찮습니다.
 *
 * 달의 경계는 한국 시간 기준입니다. (월별 보관·정리를 사람이 생각하는 달과 맞추려고)
 */
@Component
class FileRecordPartitionManager {

    private static final Logger log = LoggerFactory.getLogger(FileRecordPartitionManager.class);

    /** 이번 달 말고 앞으로 몇 달 치를 더 만들어 둘지 */
    private static final int MONTHS_AHEAD = 3;

    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter NAME_FORMAT = DateTimeFormatter.ofPattern("yyyy_MM");

    private final JdbcTemplate jdbcTemplate;

    FileRecordPartitionManager(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @EventListener(ApplicationReadyEvent.class)
    void prepareOnStartup() {
        preparePartitions();
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "Asia/Seoul")
    void prepareEveryNight() {
        preparePartitions();
    }

    /** 이번 달부터 MONTHS_AHEAD 달 뒤까지 파티션을 만들고, 기본 파티션에 줄이 있으면 경고합니다. */
    void preparePartitions() {
        YearMonth thisMonth = YearMonth.now(KOREA);
        for (int i = 0; i <= MONTHS_AHEAD; i++) {
            createPartitionIfMissing(thisMonth.plusMonths(i));
        }
        warnIfDefaultPartitionHasRows();
    }

    private void createPartitionIfMissing(YearMonth month) {
        String tableName = "file_record_" + month.format(NAME_FORMAT);
        ZonedDateTime from = month.atDay(1).atStartOfDay(KOREA);
        ZonedDateTime to = month.plusMonths(1).atDay(1).atStartOfDay(KOREA);

        // 표 이름과 날짜는 이 코드가 만든 값이라 SQL 에 바로 넣어도 안전합니다. (사용자 입력이 아님)
        String sql = "CREATE TABLE IF NOT EXISTS " + tableName
                + " PARTITION OF file_record FOR VALUES FROM ('" + from.toOffsetDateTime()
                + "') TO ('" + to.toOffsetDateTime() + "')";
        try {
            jdbcTemplate.execute(sql);
            log.debug("기록 파티션 준비: {} ({} ~ {})", tableName, from, to);
        } catch (DataAccessException e) {
            // 보통은 기본 파티션에 이미 그 달 기록이 들어가 있을 때. 기록 저장은 계속되므로 서버는 멈추지 않습니다.
            log.warn("기록 파티션 {} 을(를) 만들지 못했습니다: {}", tableName, e.getMostSpecificCause().getMessage());
        }
    }

    /** 기본 파티션은 원래 비어 있어야 합니다. 줄이 있으면 달 파티션이 제때 안 만들어졌다는 뜻입니다. */
    private void warnIfDefaultPartitionHasRows() {
        Boolean hasRows = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM file_record_default)", Boolean.class);
        if (Boolean.TRUE.equals(hasRows)) {
            log.warn("기록이 기본 파티션(file_record_default)에 들어가 있습니다. 그 달 파티션을 손으로 만들고 옮겨야 합니다.");
        }
    }
}
