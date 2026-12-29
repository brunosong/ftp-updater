package com.ftpupdater.admin.event.application.port.in;

import com.ftpupdater.admin.common.request.Operator;
import com.ftpupdater.admin.event.domain.UnsentKind;

import java.util.List;

/**
 * [입력 포트] 못 보낸 이벤트를 다시 보내거나 버리기. 한 일은 변경 기록에 남습니다.
 * 지금 보내는 중인 것은 건드리지 않습니다.
 */
public interface HandleUnsentEventUseCase {

    /**
     * "모두"는 한 번에 이만큼까지만 합니다. 아주 많이 쌓였을 때 DB 를 오래 잠그지 않게.
     * hasMore 가 true 면 화면이 이어서 또 부릅니다.
     */
    int MAX_AT_ONCE = 10_000;

    /** @param count 이번에 처리한 수 */
    record Handled(int count, boolean hasMore) {
    }

    /** 고른 것을 지금 보내게 합니다. */
    Handled resend(Operator operator, long targetId, List<Long> eventIds);

    /** 멈춘 것을 모두 다시 보내게 합니다. */
    Handled resendAllStopped(Operator operator, long targetId);

    /** 고른 것을 버립니다. 되돌릴 수 없습니다. */
    Handled discard(Operator operator, long targetId, List<Long> eventIds);

    Handled discardAll(Operator operator, long targetId, UnsentKind kind);
}
