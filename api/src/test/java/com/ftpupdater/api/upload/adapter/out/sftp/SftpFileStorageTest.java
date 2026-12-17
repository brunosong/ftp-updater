package com.ftpupdater.api.upload.adapter.out.sftp;

import com.ftpupdater.api.TestSftpServer;
import com.ftpupdater.api.upload.application.port.out.FileStorageException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * SFTP 어댑터만 따로 검사합니다. (스프링 없이, 가짜 SFTP 서버에 직접 붙여 봄)
 * 특히 "가짜 서버에는 접속하지 않는다"(서버 지문 확인)를 확인합니다.
 */
class SftpFileStorageTest {

    private static TestSftpServer sftpServer;

    @BeforeAll
    static void startServer() throws IOException {
        sftpServer = TestSftpServer.start();
    }

    @AfterAll
    static void stopServer() throws IOException {
        sftpServer.stop();
    }

    private static SftpFileStorage storageWith(String host, String fingerprint) {
        return storageWith(host, TestSftpServer.PASSWORD, fingerprint);
    }

    private static SftpFileStorage storageWith(String host, String password, String fingerprint) {
        SftpProperties properties = new SftpProperties(host, sftpServer.port(),
                TestSftpServer.USERNAME, password, fingerprint, "", Duration.ofSeconds(5), 2, Duration.ofSeconds(5));
        return new SftpFileStorage(properties);
    }

    @Test
    void 비밀번호_설정이_없으면_알기_쉬운_오류를_낸다() throws Exception {
        SftpFileStorage storage = storageWith("localhost", "", sftpServer.fingerprint());

        assertThatThrownBy(() -> storage.save("/x", "x.txt", content("A")))
                .isInstanceOf(FileStorageException.class)
                .hasMessageContaining("비밀번호");
        storage.destroy();
    }

    @Test
    void 비밀번호가_틀리면_FileStorageException() throws Exception {
        SftpFileStorage storage = storageWith("localhost", "wrong-password", sftpServer.fingerprint());

        assertThatThrownBy(() -> storage.save("/x", "x.txt", content("A")))
                .isInstanceOf(FileStorageException.class);
        storage.destroy();
    }

    private static ByteArrayInputStream content(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void 지문이_맞으면_폴더를_만들고_저장한다() throws Exception {
        SftpFileStorage storage = storageWith("localhost", sftpServer.fingerprint());

        storage.save("/a/b", "hello.txt", content("안녕"));

        assertThat(sftpServer.root().resolve("a/b/hello.txt")).hasContent("안녕");
        storage.destroy();
    }

    @Test
    void 지문이_다르면_접속을_거부하고_저장하지_않는다() throws Exception {
        SftpFileStorage storage = storageWith("localhost", "SHA256:가짜서버지문");

        assertThatThrownBy(() -> storage.save("/fake", "x.txt", content("비밀")))
                .isInstanceOf(FileStorageException.class);
        assertThat(sftpServer.root().resolve("fake")).doesNotExist();
        storage.destroy();
    }

    @Test
    void 지문_설정이_비어_있으면_접속을_거부한다() throws Exception {
        SftpFileStorage storage = storageWith("localhost", "");

        assertThatThrownBy(() -> storage.save("/empty", "x.txt", content("비밀")))
                .isInstanceOf(FileStorageException.class);
        storage.destroy();
    }

    @Test
    void 서버_주소_설정이_없으면_알기_쉬운_오류를_낸다() throws Exception {
        SftpFileStorage storage = storageWith("", sftpServer.fingerprint());

        assertThatThrownBy(() -> storage.save("/x", "x.txt", content("A")))
                .isInstanceOf(FileStorageException.class)
                .hasMessageContaining("SFTP 서버 설정이 없습니다");
        storage.destroy();
    }

    @Test
    void 같은_이름으로_다시_저장하면_바꿔_쓰고_읽고_지울_수_있다() throws Exception {
        SftpFileStorage storage = storageWith("localhost", sftpServer.fingerprint());

        storage.save("/rw", "a.txt", content("처음"));
        long savedSize = storage.save("/rw", "a.txt", content("두번째 내용"));
        assertThat(savedSize).isEqualTo("두번째 내용".getBytes(StandardCharsets.UTF_8).length);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        storage.read("/rw", "a.txt", out);
        assertThat(out.toString(StandardCharsets.UTF_8)).isEqualTo("두번째 내용");

        storage.delete("/rw", "a.txt");
        assertThat(sftpServer.root().resolve("rw/a.txt")).doesNotExist();

        storage.delete("/rw", "a.txt"); // 이미 없어도 오류 없음
        storage.destroy();
    }
}
