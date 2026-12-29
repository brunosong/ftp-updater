package com.ftpupdater.admin.event.application;

import com.ftpupdater.admin.common.request.Operator;
import com.ftpupdater.admin.event.application.port.in.EventTargetConflictException;
import com.ftpupdater.admin.event.application.port.in.EventTargetNotFoundException;
import com.ftpupdater.admin.event.application.port.in.InvalidEventTargetException;
import com.ftpupdater.admin.event.application.port.in.ManageEventTargetUseCase;
import com.ftpupdater.admin.event.application.port.out.EventTargetPort;
import com.ftpupdater.admin.event.application.port.out.SecretEncryptor;
import com.ftpupdater.admin.event.domain.EventHeader;
import com.ftpupdater.admin.event.domain.EventTarget;
import com.ftpupdater.admin.event.domain.EventTargetChangeAction;
import com.ftpupdater.admin.event.domain.EventTargetSettings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * [유스케이스 구현] 보낼 곳 만들기, 설정 바꾸기, 켜고 끄기.
 * 바꾸는 일은 같은 순서입니다: 잠금 → 확인 → 바꿈 → 변경 기록. 한 트랜잭션이라 둘 다 되거나 둘 다 안 됩니다.
 */
@Service
class ManageEventTargetService implements ManageEventTargetUseCase {

    private final EventTargetPort targetPort;
    private final EventTargetSettingsChecker checker;
    private final SecretEncryptor secretEncryptor;
    private final EventTargetChangeRecorder recorder;

    ManageEventTargetService(EventTargetPort targetPort, EventTargetSettingsChecker checker,
                             SecretEncryptor secretEncryptor, EventTargetChangeRecorder recorder) {
        this.targetPort = targetPort;
        this.checker = checker;
        this.secretEncryptor = secretEncryptor;
        this.recorder = recorder;
    }

    @Override
    @Transactional
    public EventTarget create(Operator operator, EventTargetSettings settings) {
        checker.check(settings);
        checkHeaderValues(settings, null);

        long targetId = targetPort.insert(encryptSecrets(settings), Instant.now())
                .orElseThrow(() -> nameTaken(settings));
        EventTarget created = targetPort.find(targetId).orElseThrow();
        recorder.record(operator, EventTargetChangeAction.CREATE, created, settings.describe());
        return created;
    }

    @Override
    @Transactional
    public EventTarget update(Operator operator, long targetId, EventTargetSettings settings, Instant knownUpdatedAt) {
        EventTarget before = lock(targetId);
        if (!before.updatedAt().equals(knownUpdatedAt)) {
            throw new EventTargetConflictException("그사이 다른 관리자가 바꿨습니다. 새로고침한 뒤 다시 고쳐 주세요.");
        }
        checker.check(settings);
        checkHeaderValues(settings, before.settings());

        String changes = before.settings().describeChangesTo(settings);
        if (changes.isEmpty()) {
            return before; // 이미 그대로임
        }
        if (!targetPort.update(targetId, encryptSecrets(settings), Instant.now())) {
            throw nameTaken(settings);
        }
        recorder.record(operator, EventTargetChangeAction.UPDATE, before, changes);
        return targetPort.find(targetId).orElseThrow();
    }

    @Override
    @Transactional
    public EventTarget changeEnabled(Operator operator, long targetId, boolean enabled) {
        EventTarget before = lock(targetId);
        if (before.enabled() == enabled) {
            return before; // 이미 그대로임
        }
        targetPort.updateEnabled(targetId, enabled, Instant.now());
        recorder.record(operator, enabled ? EventTargetChangeAction.ENABLE : EventTargetChangeAction.DISABLE, before, null);
        return targetPort.find(targetId).orElseThrow();
    }

    // ───────── 도우미 ─────────

    private EventTarget lock(long targetId) {
        return targetPort.lock(targetId)
                .orElseThrow(() -> new EventTargetNotFoundException("보낼 곳을 찾을 수 없습니다. (번호 " + targetId + ")"));
    }

    private static EventTargetConflictException nameTaken(EventTargetSettings settings) {
        return new EventTargetConflictException("이미 있는 이름입니다: " + settings.name());
    }

    /**
     * 값을 비워도 되는 것은 "이미 비밀로 저장된 헤더를 비밀로 그대로 둘 때"뿐입니다.
     * 비밀 표시를 풀면서 값을 비우면 거절합니다. 받아 주면 저장된 인증 키가 화면에 보이게 됩니다.
     */
    private static void checkHeaderValues(EventTargetSettings settings, EventTargetSettings before) {
        for (EventHeader header : settings.headers()) {
            if (header.value() != null) {
                continue;
            }
            EventHeader old = before == null ? null : before.findHeader(header.name());
            boolean keepsSecret = old != null && old.secret() && header.secret();
            if (!keepsSecret) {
                throw new InvalidEventTargetException("헤더의 값을 적어 주세요: " + header.name());
            }
        }
    }

    private EventTargetSettings encryptSecrets(EventTargetSettings settings) {
        List<EventHeader> headers = new ArrayList<>();
        for (EventHeader header : settings.headers()) {
            if (header.secret() && header.value() != null) {
                headers.add(new EventHeader(header.name(), encrypt(header.value()), true));
            } else {
                headers.add(header);
            }
        }
        return new EventTargetSettings(settings.name(), settings.folderPath(), settings.onNew(), settings.onOverwrite(),
                settings.onMove(), settings.onDelete(), settings.httpMethod(), settings.url(), settings.bodyType(),
                settings.bodyTemplate(), settings.maxConcurrent(), headers);
    }

    private String encrypt(String value) {
        if (!secretEncryptor.isReady()) {
            throw new InvalidEventTargetException(
                    "비밀 헤더를 저장할 수 없습니다. 관리자 서버에 암호화 키(EVENT_SECRET_KEY)가 설정되지 않았습니다.");
        }
        return secretEncryptor.encrypt(value);
    }
}
