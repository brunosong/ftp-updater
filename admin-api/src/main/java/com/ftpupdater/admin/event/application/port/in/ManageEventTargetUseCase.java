package com.ftpupdater.admin.event.application.port.in;

import com.ftpupdater.admin.common.request.Operator;
import com.ftpupdater.admin.event.domain.EventTarget;
import com.ftpupdater.admin.event.domain.EventTargetSettings;

import java.time.Instant;

/**
 * [입력 포트] 보낼 곳을 만들고 바꾸기. 정말 바뀌었을 때만 변경 기록이 남습니다.
 * 지우기는 없습니다. 어디로 보냈는지 이력이 남아야 하기 때문입니다. 안 쓰는 곳은 끄고 "알릴 작업"을 모두 뺍니다.
 */
public interface ManageEventTargetUseCase {

    /** 꺼진 채로 만듭니다. 시험 보내기로 확인한 뒤 켜게 */
    EventTarget create(Operator operator, EventTargetSettings settings);

    /** @param knownUpdatedAt 화면이 보고 있던 updatedAt. 지금 값과 다르면 그사이 다른 관리자가 고친 것이라 거절 */
    EventTarget update(Operator operator, long targetId, EventTargetSettings settings, Instant knownUpdatedAt);

    EventTarget changeEnabled(Operator operator, long targetId, boolean enabled);
}
