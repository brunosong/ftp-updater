package com.ftpupdater.api.common.db;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * 달마다 나뉜 표의 파티션을 미리 만듭니다. 기록(file_record)과 보낸 이벤트(event_history)가 같이 씁니다.
 *
 *   file_record_2026_12 : 2026-12-01 00:00 ~ 2027-01-01 00:00 (UTC)
 *   file_record_2027_01 : ...
 *
 * 그 달 파티션이 없으면 줄이 "기본 파티션(표이름_default)"으로 들어가고,
 * 그러면 나중에 그 달 파티션을 만들 수 없게 됩니다. 그래서 이번 달부터 앞으로 3달 치를 미리 만들어 둡니다.
 *
 * 이미 있는 파티션은 건너뜁니다. (CREATE TABLE IF NOT EXISTS) 서버가 여러 대여도 괜찮습니다.
 * 달의 경계는 UTC 기준입니다.
 */
@Component
public class MonthlyPartitions {

    private static final Logger log = LoggerFactory.getLogger(MonthlyPartitions.class);

    /** 이번 달 말고 앞으로 몇 달 치를 더 만들어 둘지 */
    private static final int MONTHS_AHEAD = 3;

    private static final ZoneOffset UTC = ZoneOffset.UTC;
    private static final DateTimeFormatter NAME_FORMAT = DateTimeFormatter.ofPattern("yyyy_MM");

    private final JdbcTemplate jdbcTemplate;

    MonthlyPartitions(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 이번 달부터 MONTHS_AHEAD 달 뒤까지 파티션을 만들고, 기본 파티션에 줄이 있으면 경고합니다.
     *
     * @param parentTable 달마다 나뉜 표의 이름. SQL 에 바로 들어가므로 코드에 적힌 이름만 넘기세요. (사용자 입력 금지)
     */
    public void prepare(String parentTable) {
        YearMonth thisMonth = YearMonth.now(UTC);
        for (int i = 0; i <= MONTHS_AHEAD; i++) {
            createPartitionIfMissing(parentTable, thisMonth.plusMonths(i));
        }
        warnIfDefaultPartitionHasRows(parentTable);
    }

    private void createPartitionIfMissing(String parentTable, YearMonth month) {
        String tableName = parentTable + "_" + month.format(NAME_FORMAT);
        OffsetDateTime from = month.atDay(1).atStartOfDay().atOffset(UTC);
        OffsetDateTime to = month.plusMonths(1).atDay(1).atStartOfDay().atOffset(UTC);
        String sql = "CREATE TABLE IF NOT EXISTS " + tableName
                + " PARTITION OF " + parentTable + " FOR VALUES FROM ('" + from + "') TO ('" + to + "')";
        try {
            jdbcTemplate.execute(sql);
            log.debug("달 파티션 준비: {} ({} ~ {})", tableName, from, to);
        } catch (DataAccessException e) {
            // 보통은 기본 파티션에 이미 그 달 줄이 들어가 있을 때. 저장은 계속되므로 서버는 멈추지 않습니다.
            log.warn("달 파티션 {} 을(를) 만들지 못했습니다: {}", tableName, e.getMostSpecificCause().getMessage());
        }
    }

    /** 기본 파티션은 원래 비어 있어야 합니다. 줄이 있으면 달 파티션이 제때 안 만들어졌다는 뜻입니다. */
    private void warnIfDefaultPartitionHasRows(String parentTable) {
        String defaultTable = parentTable + "_default";
        Boolean hasRows = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM " + defaultTable + ")", Boolean.class);
        if (Boolean.TRUE.equals(hasRows)) {
            log.warn("기본 파티션({})에 줄이 들어가 있습니다. 그 달 파티션을 손으로 만들고 옮겨야 합니다.", defaultTable);
        }
    }
}
