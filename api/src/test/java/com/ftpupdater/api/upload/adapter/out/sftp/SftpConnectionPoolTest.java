package com.ftpupdater.api.upload.adapter.out.sftp;

import com.ftpupdater.api.TestSftpServer;
import com.ftpupdater.api.upload.application.port.out.StorageBusyException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * SFTP 접속 보관함(커넥션 풀)이 제대로 도는지 확인합니다.
 * 테스트마다 가짜 SFTP 서버를 새로 띄워서, 서버에 붙은 접속 수를 정확히 셉니다.
 */
class SftpConnectionPoolTest {

    private TestSftpServer sftpServer;

    @BeforeEach
    void startServer() throws IOException {
        sftpServer = TestSftpServer.start();
    }

    @AfterEach
    void stopServer() throws IOException {
        sftpServer.stop();
    }

    private SftpFileStorage storageWithPool(int poolSize, Duration borrowTimeout) {
        SftpProperties properties = new SftpProperties("localhost", sftpServer.port(),
                TestSftpServer.USERNAME, TestSftpServer.PASSWORD, sftpServer.fingerprint(), "",
                Duration.ofSeconds(5), poolSize, borrowTimeout);
        return new SftpFileStorage(properties);
    }

    private static ByteArrayInputStream content(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void 여러_번_저장해도_접속은_하나를_돌려_쓴다() {
        SftpFileStorage storage = storageWithPool(5, Duration.ofSeconds(5));

        storage.save("/pool", "1.txt", content("하나"));
        storage.save("/pool", "2.txt", content("둘"));
        storage.save("/pool", "3.txt", content("셋"));

        assertThat(sftpServer.activeSessionCount()).isEqualTo(1);
        assertThat(sftpServer.root().resolve("pool/3.txt")).hasContent("셋");
        storage.destroy();
    }

    @Test
    void 서버가_접속을_끊었으면_새로_열어서_저장한다() throws Exception {
        SftpFileStorage storage = storageWithPool(5, Duration.ofSeconds(5));
        storage.save("/pool", "before.txt", content("끊기 전"));

        sftpServer.closeAllSessions(); // NAS 가 오래 놀던 접속을 끊은 상황

        storage.save("/pool", "after.txt", content("끊긴 뒤"));
        assertThat(sftpServer.root().resolve("pool/after.txt")).hasContent("끊긴 뒤");
        storage.destroy();
    }

    @Test
    void 접속을_모두_쓰는_중이면_기다리다가_StorageBusyException() throws Exception {
        SftpFileStorage storage = storageWithPool(1, Duration.ofMillis(500));

        // 첫 번째 저장: 내용을 보내다가 멈춰서 접속 하나를 계속 붙잡고 있음
        CountDownLatch sendingStarted = new CountDownLatch(1);
        CountDownLatch finishSending = new CountDownLatch(1);
        InputStream slowContent = new InputStream() {
            private boolean sent;

            @Override
            public int read() throws IOException {
                if (sent) {
                    return -1;
                }
                sendingStarted.countDown();
                waitQuietly(finishSending);
                sent = true;
                return 'A';
            }
        };
        CompletableFuture<Long> firstSave = CompletableFuture.supplyAsync(
                () -> storage.save("/pool", "slow.txt", slowContent));
        assertThat(sendingStarted.await(5, TimeUnit.SECONDS)).isTrue();

        // 두 번째 저장: 자리가 없어서 0.5초 기다린 뒤 "바쁨"
        assertThatThrownBy(() -> storage.save("/pool", "second.txt", content("둘")))
                .isInstanceOf(StorageBusyException.class);

        // 첫 번째가 끝나면 다시 쓸 수 있음
        finishSending.countDown();
        firstSave.get(5, TimeUnit.SECONDS);
        storage.save("/pool", "third.txt", content("셋"));
        assertThat(sftpServer.root().resolve("pool/third.txt")).hasContent("셋");
        storage.destroy();
    }

    private static void waitQuietly(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
