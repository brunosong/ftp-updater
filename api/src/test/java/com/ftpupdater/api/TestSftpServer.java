package com.ftpupdater.api;

import org.apache.sshd.common.config.keys.KeyUtils;
import org.apache.sshd.common.file.virtualfs.VirtualFileSystemFactory;
import org.apache.sshd.server.SshServer;
import org.apache.sshd.server.keyprovider.SimpleGeneratorHostKeyProvider;
import org.apache.sshd.sftp.server.SftpSubsystemFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.util.List;

/**
 * 테스트용 가짜 SFTP 서버. (Apache MINA SSHD 로 내 PC 안에 잠깐 띄움)
 *
 * - 빈 포트를 자동으로 골라 씁니다.
 * - SFTP 의 "/" 는 임시 폴더(root())입니다. 올라간 파일은 root() 아래에서 확인할 수 있습니다.
 */
public class TestSftpServer {

    public static final String USERNAME = "tester";
    public static final String PASSWORD = "test-sftp-password"; // 테스트 전용 가짜 비밀번호

    private final SshServer server;
    private final Path root;

    private TestSftpServer(SshServer server, Path root) {
        this.server = server;
        this.root = root;
    }

    public static TestSftpServer start() throws IOException {
        Path root = Files.createTempDirectory("test-sftp-");

        SshServer server = SshServer.setUpDefaultServer();
        server.setHost("localhost");
        server.setPort(0); // 0 = 빈 포트 아무거나
        server.setKeyPairProvider(new SimpleGeneratorHostKeyProvider()); // 서버 열쇠를 메모리에 새로 만듦
        server.setPasswordAuthenticator((username, password, session) ->
                USERNAME.equals(username) && PASSWORD.equals(password));
        server.setSubsystemFactories(List.of(new SftpSubsystemFactory()));
        server.setFileSystemFactory(new VirtualFileSystemFactory(root));
        server.start();

        return new TestSftpServer(server, root);
    }

    public int port() {
        return server.getPort();
    }

    public Path root() {
        return root;
    }

    /** 이 서버의 지문 (설정 app.sftp.host-key-fingerprint 에 넣을 값) */
    public String fingerprint() {
        try {
            KeyPair keyPair = server.getKeyPairProvider().loadKeys(null).iterator().next();
            return KeyUtils.getFingerPrint(keyPair.getPublic());
        } catch (Exception e) {
            throw new IllegalStateException("테스트 SFTP 서버 지문을 읽지 못했습니다.", e);
        }
    }

    /** 지금 이 서버에 붙어 있는 접속 수 */
    public int activeSessionCount() {
        return server.getActiveSessions().size();
    }

    /** 붙어 있는 접속을 서버 쪽에서 모두 끊습니다. (NAS 가 오래 놀던 접속을 끊는 상황 흉내) */
    public void closeAllSessions() throws IOException {
        for (var session : server.getActiveSessions()) {
            session.close();
        }
    }

    public void stop() throws IOException {
        server.stop();
    }
}
