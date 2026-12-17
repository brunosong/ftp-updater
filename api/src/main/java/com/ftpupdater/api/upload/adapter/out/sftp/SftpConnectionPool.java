package com.ftpupdater.api.upload.adapter.out.sftp;

import com.ftpupdater.api.upload.application.port.out.StorageBusyException;
import org.apache.sshd.client.SshClient;
import org.apache.sshd.client.session.ClientSession;
import org.apache.sshd.common.config.keys.KeyUtils;
import org.apache.sshd.sftp.client.SftpClient;
import org.apache.sshd.sftp.client.SftpClientFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.SocketAddress;
import java.security.PublicKey;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * SFTP 접속 보관함 (커넥션 풀). 접속을 매번 새로 열지 않고, 열어 둔 접속을 돌려 가며 씁니다.
 * 접속(연결 → 암호 협상 → 로그인)에는 시간이 걸려서, 작은 파일을 많이 올릴 때 특히 빨라집니다.
 *
 * 쓰는 법 (SftpFileStorage):
 *   SftpConnection connection = pool.borrow();   빌리기
 *   ... connection.sftp() 로 작업 ...
 *   pool.giveBack(connection);                   잘 끝났으면 돌려주기
 *   pool.discard(connection);                    오류가 났으면 버리기
 *
 * 규칙:
 *   - 동시에 빌려 갈 수 있는 접속은 최대 poolSize 개. 그래서 NAS 에 동시에 열리는 접속도 그만큼으로 제한됩니다.
 *   - 다 빌려 갔으면 borrowTimeout 만큼 기다리고, 그래도 차례가 안 오면 StorageBusyException.
 *   - 빌려줄 때 접속이 살아 있는지 확인합니다. 죽었으면 버리고 새로 엽니다.
 *   - 작업 중 오류가 난 접속은 돌려받지 않고 버립니다. (반쯤 망가진 접속을 다음 작업이 받지 않게)
 *   - 한 접속은 한 번에 한 작업만 씁니다.
 *
 * 보안: 접속할 서버가 진짜인지 "서버 지문"으로 확인합니다. (가짜 서버에 비밀번호와 파일을 보내지 않게)
 */
class SftpConnectionPool {

    private static final Logger log = LoggerFactory.getLogger(SftpConnectionPool.class);

    private final SftpProperties properties;
    private final SshClient sshClient;

    /** 지금 빌려 갈 수 있는 남은 개수. 처음에는 poolSize 개 */
    private final Semaphore availableCount;

    /** 돌려받아서 쉬고 있는 접속들 */
    private final BlockingQueue<SftpConnection> idleConnections = new LinkedBlockingQueue<>();

    SftpConnectionPool(SftpProperties properties) {
        this.properties = properties;
        this.availableCount = new Semaphore(properties.poolSize());
        this.sshClient = SshClient.setUpDefaultClient();
        this.sshClient.setServerKeyVerifier(this::isTrustedServer);
        this.sshClient.start();
    }

    // ═════════════════════════ 빌리기 / 돌려주기 ═════════════════════════

    /**
     * 접속을 하나 빌려줍니다. 쉬고 있는 접속이 있으면 그것을, 없으면 새로 엽니다.
     *
     * @throws StorageBusyException 기다려도 차례가 오지 않았을 때
     * @throws IOException          새 접속을 열지 못했을 때 (주소, 비밀번호, 서버 지문 등)
     */
    SftpConnection borrow() throws IOException {
        waitForTurn();
        try {
            return takeIdleOrOpenNew();
        } catch (IOException | RuntimeException e) {
            availableCount.release(); // 못 빌려 갔으니 자리를 돌려놓음
            throw e;
        }
    }

    /** 잘 쓴 접속을 돌려받아 다음 작업이 쓰게 둡니다. */
    void giveBack(SftpConnection connection) {
        idleConnections.offer(connection);
        availableCount.release();
    }

    /** 오류가 난 접속은 닫아서 버립니다. 자리는 비워서 다음 작업이 새로 열 수 있게 합니다. */
    void discard(SftpConnection connection) {
        connection.close();
        availableCount.release();
    }

    /** 서버가 꺼질 때: 쉬고 있는 접속을 모두 닫고 SSH 클라이언트도 멈춥니다. */
    void closeAll() {
        SftpConnection connection = idleConnections.poll();
        while (connection != null) {
            connection.close();
            connection = idleConnections.poll();
        }
        sshClient.stop();
    }

    /** 빌려 갈 자리가 날 때까지 borrowTimeout 만큼 기다립니다. */
    private void waitForTurn() {
        boolean gotTurn;
        try {
            gotTurn = availableCount.tryAcquire(properties.borrowTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new StorageBusyException("저장소 접속을 기다리다가 멈췄습니다. 잠시 후 다시 시도하세요.");
        }

        if (!gotTurn) {
            log.warn("SFTP 접속 {}개를 모두 쓰는 중이라 {} 기다렸지만 차례가 오지 않았습니다.",
                    properties.poolSize(), properties.borrowTimeout());
            throw new StorageBusyException("지금 파일 저장소를 쓰는 작업이 많습니다. 잠시 후 다시 시도하세요.");
        }
    }

    /** 쉬고 있는 접속 중 살아 있는 것을 꺼냅니다. 끊긴 것은 버립니다. 하나도 없으면 새로 엽니다. */
    private SftpConnection takeIdleOrOpenNew() throws IOException {
        SftpConnection idle = idleConnections.poll();
        while (idle != null) {
            if (idle.isAlive()) {
                log.debug("SFTP 접속을 다시 씁니다.");
                return idle;
            }
            log.debug("끊긴 SFTP 접속을 버립니다.");
            idle.close();
            idle = idleConnections.poll();
        }
        return openNew();
    }

    // ═════════════════════════ 새 접속 열기 ═════════════════════════

    /** SFTP 서버에 접속하고 로그인한 뒤 SFTP 를 엽니다. */
    private SftpConnection openNew() throws IOException {
        ClientSession session = sshClient
                .connect(properties.username(), properties.host(), properties.port())
                .verify(properties.timeout())
                .getSession();
        try {
            session.addPasswordIdentity(properties.password());
            session.auth().verify(properties.timeout());
            SftpClient sftp = SftpClientFactory.instance().createSftpClient(session);
            log.info("SFTP 새 접속을 열었습니다. ({}:{})", properties.host(), properties.port());
            return new SftpConnection(session, sftp);
        } catch (IOException e) {
            session.close();
            throw e;
        }
    }

    /**
     * 접속한 서버가 설정한 지문(hostKeyFingerprint)의 서버가 맞는지 확인합니다.
     * 설정이 비어 있으면 거부하고, 처음 설정할 수 있게 실제 지문을 로그로 알려줍니다.
     */
    private boolean isTrustedServer(ClientSession session, SocketAddress address, PublicKey serverKey) {
        String actualFingerprint = KeyUtils.getFingerPrint(serverKey);
        String expectedFingerprint = properties.hostKeyFingerprint();

        if (expectedFingerprint == null || expectedFingerprint.isBlank()) {
            log.warn("SFTP 서버 지문이 설정되지 않아 접속을 거부합니다. {} 의 지문은 {} 입니다. "
                    + "맞는 서버라면 app.sftp.host-key-fingerprint 에 넣으세요.", address, actualFingerprint);
            return false;
        }
        if (!expectedFingerprint.equals(actualFingerprint)) {
            log.warn("SFTP 서버 지문이 설정과 다릅니다! 접속을 거부합니다. 설정 {}, 실제 {} ({})",
                    expectedFingerprint, actualFingerprint, address);
            return false;
        }
        return true;
    }
}
