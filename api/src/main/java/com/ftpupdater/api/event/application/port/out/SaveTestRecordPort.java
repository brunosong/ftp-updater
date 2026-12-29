package com.ftpupdater.api.event.application.port.out;

import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.event.domain.SendTarget;

import java.time.Instant;

/** [출력 포트] 시험 보내기를 보낼 곳 변경 기록(event_target_change_record)에 남깁니다. */
public interface SaveTestRecordPort {

    void saveTest(Requester requester, SendTarget target, String detail, Instant testedAt);
}
