package com.ftpupdater.api.event.application;

import com.ftpupdater.api.event.application.port.in.SendEventsUseCase;
import com.ftpupdater.api.event.application.port.out.EventQueuePort;
import com.ftpupdater.api.event.application.port.out.LoadEventTargetPort;
import com.ftpupdater.api.event.application.port.out.SendEventPort;
import com.ftpupdater.api.event.domain.RetryPlan;
import com.ftpupdater.api.event.domain.SendResult;
import com.ftpupdater.api.event.domain.SendTarget;
import com.ftpupdater.api.event.domain.WaitingEvent;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;

/**
 * [유스케이스 구현] 이벤트 워커. 쌓인 이벤트를 꺼내 한꺼번에 많이 보냅니다.
 *
 * 5초마다 불리면 (EventSendScheduler) 켜 둔 보낼 곳마다 "나눠 주는 일"을 하나씩 시작합니다. (sendAll)
 *   1) 동시에 보낼 수 있는 만큼(기본 100건) 이벤트를 한 번에 가져옵니다.
 *   2) 이벤트마다 가상 스레드를 하나씩 만들어 동시에 보냅니다.
 *   3) 하나라도 끝나면 그만큼 자리가 났으므로, 5초를 기다리지 않고 바로 더 가져옵니다.
 *   4) 가져올 것도, 보내는 중인 것도 없으면 끝납니다.
 * 보낼 곳마다 따로 돌아서, 느린 곳이 다른 곳을 막지 않습니다.
 *
 * 보내는 동안에는 DB 를 붙잡지 않습니다. (가져오기, 보내기, 결과 적기가 따로)
 * 보낸 뒤 결과를 적기 전에 서버가 꺼지면 같은 이벤트가 한 번 더 갑니다. 받는 쪽은 이벤트 번호로 거를 수 있습니다.
 */
@Service
class EventSendService implements SendEventsUseCase {

    private static final Logger log = LoggerFactory.getLogger(EventSendService.class);

    /** 이 시간이 지나도 결과가 없으면 보내던 서버가 꺼진 것으로 봅니다. 답을 기다리는 시간(10초)보다 넉넉히 깁니다. */
    static final Duration GIVE_UP_AFTER = Duration.ofMinutes(1);

    /**
     * 워커가 동시에 쓰는 DB 접속 수. 수백 건이 한꺼번에 끝나도 이만큼만 씁니다.
     * 서버의 DB 접속은 모두 10개뿐이라, 워커가 다 가져가면 올리기와 목록 보기가 기다리게 됩니다.
     */
    private static final int MAX_DB_CONNECTIONS = 3;

    private final LoadEventTargetPort loadEventTargetPort;
    private final EventQueuePort eventQueuePort;
    private final SendEventPort sendEventPort;

    private final ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor();
    private final Semaphore dbTurns = new Semaphore(MAX_DB_CONNECTIONS);
    private final Set<Long> runningTargets = ConcurrentHashMap.newKeySet(); // 이 서버에서 이미 보내고 있는 곳

    EventSendService(LoadEventTargetPort loadEventTargetPort, EventQueuePort eventQueuePort, SendEventPort sendEventPort) {
        this.loadEventTargetPort = loadEventTargetPort;
        this.eventQueuePort = eventQueuePort;
        this.sendEventPort = sendEventPort;
    }

    @Override
    public void startSending() {
        for (long targetId : loadEventTargetPort.findEnabledIds()) {
            if (runningTargets.add(targetId)) {
                threads.execute(() -> run(targetId));
            }
        }
    }

    /** 서버가 꺼질 때: 보내던 것을 멈춥니다. 결과를 못 적은 이벤트는 1분 뒤에 다른 서버나 다시 켜진 서버가 보냅니다. */
    @PreDestroy
    void stop() {
        threads.shutdownNow();
    }

    private void run(long targetId) {
        try {
            sendAll(targetId);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // 서버가 꺼지는 중
        } catch (RuntimeException e) {
            log.warn("이벤트 보내기가 멈췄습니다. 5초 뒤에 다시 합니다 (보낼 곳 #{}): {}", targetId, e.getMessage());
        } finally {
            runningTargets.remove(targetId);
        }
    }

    /** 한 곳에 보낼 것이 없어질 때까지 나눠 줍니다. */
    private void sendAll(long targetId) throws InterruptedException {
        Semaphore finished = new Semaphore(0); // 끝난 수를 셈
        int sendingCount = 0;
        while (true) {
            List<WaitingEvent> events = take(targetId);
            if (!events.isEmpty()) {
                SendTarget target = loadEventTargetPort.findSendTarget(targetId).orElseThrow(); // 가져올 때마다 읽어서 설정을 바꾸면 곧 반영됨
                for (WaitingEvent event : events) {
                    threads.execute(() -> sendOne(target, event, finished));
                }
                sendingCount += events.size();
            }
            if (sendingCount == 0) {
                return;
            }
            // 하나가 끝날 때까지 기다렸다가, 그사이 끝난 것까지 한꺼번에 셉니다. 바쁠수록 여러 건을 묶어서 가져오게 됩니다.
            finished.acquire();
            sendingCount -= 1 + finished.drainPermits();
        }
    }

    private List<WaitingEvent> take(long targetId) throws InterruptedException {
        Instant now = Instant.now();
        dbTurns.acquire();
        try {
            return eventQueuePort.takeDue(targetId, now, now.plus(GIVE_UP_AFTER));
        } finally {
            dbTurns.release();
        }
    }

    private void sendOne(SendTarget target, WaitingEvent event, Semaphore finished) {
        try {
            SendResult result = sendEventPort.send(target, event);
            writeResult(target, event, result);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // 서버가 꺼지는 중
        } catch (RuntimeException e) {
            // DB 가 잠깐 끊긴 경우 등. 이벤트는 "보내는 중"으로 남고 1분 뒤에 다시 보냅니다.
            log.warn("이벤트를 보낸 결과를 적지 못했습니다 {}: {}", event.eventId(), e.getMessage());
        } finally {
            finished.release();
        }
    }

    private void writeResult(SendTarget target, WaitingEvent event, SendResult result) throws InterruptedException {
        Instant now = Instant.now();
        dbTurns.acquire();
        try {
            if (result.succeeded()) {
                eventQueuePort.markSent(event, result.httpStatus(), now);
                log.debug("이벤트 보냄 {} → {}: {} {}/{} ({})", event.eventId(), target.name(), event.action(),
                        event.folderPath(), event.fileName(), result.httpStatus());
                return;
            }
            Optional<Instant> nextAttemptAt = RetryPlan.nextAttempt(event, now);
            eventQueuePort.markFailed(event, result, nextAttemptAt);
            logFailure(target, event, result, nextAttemptAt);
        } finally {
            dbTurns.release();
        }
    }

    private static void logFailure(SendTarget target, WaitingEvent event, SendResult result, Optional<Instant> nextAttemptAt) {
        if (nextAttemptAt.isPresent()) {
            log.warn("이벤트를 못 보냄 {} → {} ({}번째): {}. 다시 보낼 시각 {}", event.eventId(), target.name(),
                    event.attemptCount(), result.error(), nextAttemptAt.get());
        } else {
            log.error("이벤트를 하루 동안 못 보내서 멈춤 {} → {} ({}번): {}", event.eventId(), target.name(),
                    event.attemptCount(), result.error());
        }
    }
}
