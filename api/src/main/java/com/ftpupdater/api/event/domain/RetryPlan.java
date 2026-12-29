package com.ftpupdater.api.event.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 보내지 못한 이벤트를 언제 다시 보낼지 정합니다.
 * 1분, 5분, 30분, 2시간 뒤, 그다음부터 6시간마다. 처음 보낸 때부터 하루가 지나면 멈춥니다.
 * 받는 쪽이 꺼져 있을 때 계속 두드리지 않으려고 간격을 늘려 갑니다.
 */
public final class RetryPlan {

    private static final List<Duration> FIRST_WAITS = List.of(
            Duration.ofMinutes(1), Duration.ofMinutes(5), Duration.ofMinutes(30), Duration.ofHours(2));
    private static final Duration LATER_WAIT = Duration.ofHours(6);
    private static final Duration GIVE_UP_AFTER = Duration.ofDays(1);

    private RetryPlan() {
    }

    /** @return 다시 보낼 시각. 이제 그만 보내야 하면 비어 있음 (관리자가 화면에서 다시 보낼 수 있음) */
    public static Optional<Instant> nextAttempt(WaitingEvent event, Instant now) {
        if (!now.isBefore(event.firstAttemptAt().plus(GIVE_UP_AFTER))) {
            return Optional.empty();
        }
        if (event.attemptCount() > FIRST_WAITS.size()) {
            return Optional.of(now.plus(LATER_WAIT));
        }
        return Optional.of(now.plus(FIRST_WAITS.get(event.attemptCount() - 1)));
    }
}
