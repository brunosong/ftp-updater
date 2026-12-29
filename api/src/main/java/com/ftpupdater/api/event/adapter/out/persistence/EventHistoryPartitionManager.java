package com.ftpupdater.api.event.adapter.out.persistence;

import com.ftpupdater.api.common.db.MonthlyPartitions;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 보낸 이벤트 표(event_history)의 달 파티션을 미리 만듭니다. (만드는 방법과 이유: MonthlyPartitions)
 *
 * 언제 도나:
 *   - 서버가 켜질 때 한 번
 *   - 매일 18:00 UTC (한국 새벽 3시: 사용자가 적은 시간)
 */
@Component
class EventHistoryPartitionManager {

    private static final String TABLE = "event_history";

    private final MonthlyPartitions monthlyPartitions;

    EventHistoryPartitionManager(MonthlyPartitions monthlyPartitions) {
        this.monthlyPartitions = monthlyPartitions;
    }

    @EventListener(ApplicationReadyEvent.class)
    void prepareOnStartup() {
        monthlyPartitions.prepare(TABLE);
    }

    @Scheduled(cron = "0 0 18 * * *", zone = "UTC")
    void prepareEveryNight() {
        monthlyPartitions.prepare(TABLE);
    }
}
