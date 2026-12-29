package com.ftpupdater.api;

import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.event.application.port.in.SendEventsUseCase;
import com.ftpupdater.api.event.application.port.in.TestEventTargetUseCase;
import com.ftpupdater.api.record.FileAction;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.FileRecorder;
import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * 이벤트 워커가 쌓인 이벤트를 실제로 보내는지, 받는 척하는 서버를 띄워서 확인합니다.
 * 확인하는 것: 이벤트가 빠지거나 순서가 바뀌거나 두 번 가는 경우, 허용하지 않은 곳을 부르는 경우.
 */
@SpringBootTest(properties = {
        "app.event.allowed-hosts=127.0.0.1",
        "app.event.secret-key=" + EventSendTests.SECRET_KEY})
@ActiveProfiles("test")
class EventSendTests {

    /** 테스트용 가짜 키 (32바이트) */
    static final String SECRET_KEY = "MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=";

    /** 받는 쪽이 받은 요청 하나 */
    private record Received(String fileName, String body, String eventId, String authorization) {
    }

    @Autowired
    private ApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private FileRecorder fileRecorder;

    @Autowired
    private SendEventsUseCase sendEventsUseCase;

    @Autowired
    private TestEventTargetUseCase testEventTargetUseCase;

    private HttpServer receiver;
    private final List<Received> received = new CopyOnWriteArrayList<>();
    private final AtomicInteger nowReceiving = new AtomicInteger();
    private final AtomicInteger mostAtOnce = new AtomicInteger();
    private volatile String failingFile = "";   // 이 이름이 오면 500 으로 답함
    private volatile int answer = 200;
    private String folder;

    @BeforeEach
    void setUp() throws IOException {
        folder = "/보내기-" + UUID.randomUUID().toString().substring(0, 8);
        receiver = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        receiver.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        receiver.createContext("/hook", this::receive);
        receiver.start();
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM event_waiting");
        jdbc.update("DELETE FROM event_history");
        jdbc.update("DELETE FROM event_target_header");
        jdbc.update("DELETE FROM event_target");
        receiver.stop(0);
    }

    // ───────── 받는 척하는 서버 ─────────

    private void receive(HttpExchange exchange) throws IOException {
        mostAtOnce.accumulateAndGet(nowReceiving.incrementAndGet(), Math::max);
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String fileName = JsonPath.read(body, "$.name");
        received.add(new Received(fileName, body, exchange.getRequestHeaders().getFirst("X-Event-Id"),
                exchange.getRequestHeaders().getFirst("Authorization")));
        try {
            Thread.sleep(20);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        nowReceiving.decrementAndGet();
        exchange.getResponseHeaders().add("Location", "/hook"); // answer 가 302 일 때만 뜻이 있음
        exchange.sendResponseHeaders(fileName.equals(failingFile) ? 500 : answer, -1);
        exchange.close();
    }

    // ───────── 도우미 ─────────

    private long addTarget(String host) {
        return jdbc.queryForObject("INSERT INTO event_target (name, enabled, folder_path, on_new, on_overwrite, on_move, on_delete,"
                        + " http_method, url, body_type, body_template, created_at, updated_at)"
                        + " VALUES ('CMS', true, ?, true, true, true, true, 'POST', ?, 'JSON',"
                        + " '{\"name\":\"{{파일이름}}\",\"folder\":\"{{폴더}}\",\"from\":\"{{이전폴더}}\",\"size\":{{크기}},\"who\":\"{{올린사람}}\"}',"
                        + " now(), now()) RETURNING id",
                Long.class, folder, "http://" + host + ":" + receiver.getAddress().getPort() + "/hook?file={{파일이름}}");
    }

    private void record(FileAction action, String fileName) {
        fileRecorder.save(FileRecord.create("kim", "kim님", action, folder, fileName, 10, "127.0.0.1", "1.0", Instant.now()));
    }

    private int count(String table, String condition) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table + " WHERE " + condition, Integer.class);
    }

    /** 될 때까지 기다립니다. 그동안 실제 시계처럼 워커를 반복해서 부릅니다. (앞의 보내기가 막 끝나는 중이면 한 번은 넘어가므로) */
    private void waitUntil(String table, String condition, int count) {
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            sendEventsUseCase.startSending();
            assertThat(count(table, condition)).isEqualTo(count);
        });
    }

    private List<String> receivedNames() {
        List<String> names = new ArrayList<>();
        for (Received one : received) {
            names.add(one.fileName());
        }
        return names;
    }

    // ───────── 시험 ─────────

    @Test
    void 빈칸을_채워_보내고_보낸_이력으로_옮긴다() throws Exception {
        long targetId = addTarget("127.0.0.1");
        jdbc.update("INSERT INTO event_target_header VALUES (?, 'Authorization', ?, true)", targetId, encrypt("Bearer secret-abc"));
        String oddName = "회의 \"최종\" \\ {{크기}} & 100%.mp4";
        fileRecorder.save(FileRecord.createMove("kim", "kim님", folder, folder + "/보관", oddName, 1234,
                "127.0.0.1", "1.0", Instant.now(), UUID.randomUUID().toString()));

        sendEventsUseCase.startSending();
        waitUntil("event_history", "http_status = 200 AND attempt_count = 1", 1);

        Received one = received.getFirst();
        Map<String, Object> body = JsonPath.read(one.body(), "$");
        assertThat(body).isEqualTo(Map.of("name", oddName, "folder", folder + "/보관", "from", folder, "size", 1234, "who", "kim님"));
        assertThat(one.authorization()).isEqualTo("Bearer secret-abc");
        assertThat(one.eventId()).isEqualTo(jdbc.queryForObject("SELECT event_id FROM event_history", String.class));
        assertThat(count("event_waiting", "true")).isZero();
    }

    @Test
    void 실패하면_같은_번호로_다시_보내고_하루가_지나면_멈춘다() {
        addTarget("127.0.0.1");
        failingFile = "a.mp4";
        record(FileAction.NEW, "a.mp4");

        sendEventsUseCase.startSending();
        waitUntil("event_waiting", "status = 'WAITING' AND last_http_status = 500 AND next_attempt_at > now() + interval '50 seconds'", 1);

        jdbc.update("UPDATE event_waiting SET next_attempt_at = now(), first_attempt_at = now() - interval '25 hours'");
        sendEventsUseCase.startSending();
        waitUntil("event_waiting", "status = 'STOPPED' AND attempt_count = 2", 1);

        // 관리자가 다시 보내기를 누른 것처럼
        failingFile = "";
        jdbc.update("UPDATE event_waiting SET status = 'WAITING', next_attempt_at = now(), first_attempt_at = NULL");
        sendEventsUseCase.startSending();
        waitUntil("event_history", "true", 1);

        assertThat(received).extracting(Received::eventId).hasSize(3).containsOnly(received.getFirst().eventId());
    }

    @Test
    void 같은_파일의_앞선_이벤트가_실패하면_뒤의_것은_기다리고_다른_파일은_보낸다() {
        addTarget("127.0.0.1");
        failingFile = "a.mp4";
        record(FileAction.NEW, "a.mp4");
        fileRecorder.save(FileRecord.createMove("kim", "kim님", folder, folder + "/보관", "a.mp4", 1,
                "127.0.0.1", "1.0", Instant.now(), UUID.randomUUID().toString()));
        fileRecorder.save(FileRecord.create("kim", "kim님", FileAction.DELETE, folder + "/보관", "a.mp4", 1, "127.0.0.1", "1.0", Instant.now()));
        record(FileAction.NEW, "b.mp4");

        sendEventsUseCase.startSending();
        waitUntil("event_history", "true", 1);
        waitUntil("event_waiting", "status = 'WAITING' AND attempt_count = 1", 1);
        sendEventsUseCase.startSending();
        assertThat(count("event_waiting", "attempt_count = 0")).isEqualTo(2); // 옮김, 지움은 손대지 않음

        failingFile = "";
        jdbc.update("UPDATE event_waiting SET next_attempt_at = now()");
        sendEventsUseCase.startSending();
        waitUntil("event_history", "true", 4);
        assertThat(jdbc.queryForList("SELECT action FROM event_history WHERE file_name = 'a.mp4' ORDER BY sent_at", String.class))
                .containsExactly("NEW", "MOVE", "DELETE");
    }

    @Test
    void 여러_워커가_함께_돌아도_동시에_보내는_수를_넘지_않고_한_번씩만_보낸다() {
        addTarget("127.0.0.1");
        jdbc.update("UPDATE event_target SET max_concurrent = 5");
        List<FileRecord> records = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            records.add(FileRecord.createMove("kim", "kim님", "/다른곳", folder, i + ".mp4", 1,
                    "127.0.0.1", "1.0", Instant.now(), "move"));
        }
        fileRecorder.saveAll(records);

        // 서버가 여러 대인 것처럼: 이 서버의 워커와, 따로 만든 워커 셋이 함께 가져감
        sendEventsUseCase.startSending();
        for (int i = 0; i < 3; i++) {
            otherServerWorker().startSending();
        }
        // 다시 부르지 않아도 끝까지 이어서 보냄
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> assertThat(count("event_history", "true")).isEqualTo(200));

        assertThat(mostAtOnce.get()).isLessThanOrEqualTo(5);
        assertThat(receivedNames()).hasSize(200).doesNotHaveDuplicates();
    }

    @Test
    void 보내다_서버가_꺼진_것은_시간이_지나면_다시_보낸다() {
        addTarget("127.0.0.1");
        record(FileAction.NEW, "a.mp4");
        jdbc.update("UPDATE event_waiting SET status = 'SENDING', attempt_count = 1, first_attempt_at = now(),"
                + " next_attempt_at = now() + interval '1 minute'");
        sendEventsUseCase.startSending();
        assertThat(count("event_waiting", "status = 'SENDING' AND attempt_count = 1")).isEqualTo(1); // 아직은 건드리지 않음

        jdbc.update("UPDATE event_waiting SET next_attempt_at = now() - interval '1 second'");
        sendEventsUseCase.startSending();
        waitUntil("event_history", "attempt_count = 2", 1);
    }

    @Test
    void 허용하지_않은_서버는_부르지_않고_다른_주소로_가라는_답도_따라가지_않는다() {
        addTarget("localhost"); // 허용한 것은 127.0.0.1 뿐
        record(FileAction.NEW, "a.mp4");
        sendEventsUseCase.startSending();
        waitUntil("event_waiting", "status = 'WAITING' AND last_error LIKE '허용하지 않은 서버%'", 1);
        assertThat(received).isEmpty();

        jdbc.update("UPDATE event_target SET url = replace(url, 'localhost', '127.0.0.1')");
        jdbc.update("UPDATE event_waiting SET next_attempt_at = now()");
        answer = 302;
        sendEventsUseCase.startSending();
        waitUntil("event_waiting", "last_http_status = 302", 1);
        assertThat(received).hasSize(1);
    }

    @Test
    void 꺼_둔_곳은_쌓기만_하고_켜면_이어서_보낸다() {
        addTarget("127.0.0.1");
        jdbc.update("UPDATE event_target SET enabled = false");
        record(FileAction.NEW, "a.mp4");
        sendEventsUseCase.startSending();
        assertThat(count("event_waiting", "attempt_count = 0")).isEqualTo(1);

        jdbc.update("UPDATE event_target SET enabled = true");
        sendEventsUseCase.startSending();
        waitUntil("event_history", "true", 1);
    }

    @Test
    void 시험_보내기는_꺼_둔_곳에도_바로_보내고_누가_했는지_남긴다() throws Exception {
        long targetId = addTarget("127.0.0.1");
        jdbc.update("UPDATE event_target SET enabled = false");
        Requester admin = new Requester("admin", "관리자", "127.0.0.1", null);

        assertThat(testEventTargetUseCase.sendTest(admin, targetId).succeeded()).isTrue();
        answer = 500;
        assertThat(testEventTargetUseCase.sendTest(admin, targetId).error()).contains("500");

        assertThat(receivedNames()).containsOnly("시험 보내기.txt").hasSize(2);
        assertThat(count("event_waiting", "true")).isZero(); // 실패해도 다시 보내지 않음
        assertThat(jdbc.queryForList("SELECT changed_by_username || ' ' || action || ' ' || left(detail, 2)"
                + " FROM event_target_change_record WHERE target_id = ? ORDER BY id", String.class, targetId))
                .containsExactly("admin TEST 성공", "admin TEST 실패");
    }

    private SendEventsUseCase otherServerWorker() {
        return context.getAutowireCapableBeanFactory().createBean(sendEventsUseCase.getClass());
    }

    /** 관리자 서버가 저장할 모양으로 암호화: Base64(임의 값 12바이트 + AES-GCM) */
    private static String encrypt(String text) throws Exception {
        byte[] iv = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12}; // 테스트라서 정해 둔 값
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(Base64.getDecoder().decode(SECRET_KEY), "AES"), new GCMParameterSpec(128, iv));
        byte[] encrypted = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
        byte[] all = new byte[iv.length + encrypted.length];
        System.arraycopy(iv, 0, all, 0, iv.length);
        System.arraycopy(encrypted, 0, all, iv.length, encrypted.length);
        return Base64.getEncoder().encodeToString(all);
    }
}
