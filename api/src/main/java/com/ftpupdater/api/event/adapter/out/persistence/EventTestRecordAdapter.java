package com.ftpupdater.api.event.adapter.out.persistence;

import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.event.application.port.out.SaveTestRecordPort;
import com.ftpupdater.api.event.domain.SendTarget;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;

/**
 * [출력 어댑터] 시험 보내기를 변경 기록에 남깁니다. 다른 변경 기록(만들기, 바꾸기 등)은 관리자 서버가 같은 표에 남깁니다.
 */
@Component
class EventTestRecordAdapter implements SaveTestRecordPort {

    private final JdbcTemplate jdbcTemplate;

    EventTestRecordAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void saveTest(Requester requester, SendTarget target, String detail, Instant testedAt) {
        jdbcTemplate.update("""
                INSERT INTO event_target_change_record (changed_at, changed_by_username, changed_by_name, client_ip,
                                                        action, target_id, target_name, detail)
                VALUES (?, ?, ?, ?, 'TEST', ?, ?, ?)
                """, testedAt.atOffset(ZoneOffset.UTC), requester.username(), requester.displayName(), requester.clientIp(),
                target.id(), target.name(), detail);
    }
}
