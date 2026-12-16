package com.ftpupdater.api.upload.adapter.out.sftp;

import com.ftpupdater.api.upload.application.port.out.DownloadTarget;
import com.ftpupdater.api.upload.application.port.out.FileStorageException;
import com.ftpupdater.api.upload.application.port.out.FileStoragePort;
import com.ftpupdater.api.upload.application.port.out.StorageFileInfo;
import com.ftpupdater.api.upload.application.port.out.StorageFolderVisitor;
import com.ftpupdater.api.upload.application.port.out.UploadTarget;
import com.ftpupdater.api.upload.domain.FolderPaths;
import org.apache.sshd.client.SshClient;
import org.apache.sshd.client.session.ClientSession;
import org.apache.sshd.common.config.keys.KeyUtils;
import org.apache.sshd.sftp.client.SftpClient;
import org.apache.sshd.sftp.client.SftpClientFactory;
import org.apache.sshd.sftp.common.SftpConstants;
import org.apache.sshd.sftp.common.SftpException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.SocketAddress;
import java.security.PublicKey;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * [출력 어댑터] 파일 저장소 포트(FileStoragePort)를 SFTP로 구현합니다. (Apache MINA SSHD 라이브러리 사용)
 *
 * 업로드 한 건마다 SFTP 서버에 접속 → 로그인 → 저장 → 접속 끊기 를 합니다.
 * 저장소 훑기(동기화)는 한 번 접속해서 모든 폴더를 다 읽고 끊습니다.
 *
 * 설정 app.storage.type 이 sftp 일 때(또는 비어 있을 때) 씁니다.
 * SFTP 에는 "임시 업로드 주소" 기능이 없어서, 파일은 클라이언트 → API 서버 → SFTP 로 갑니다.
 *
 * 보안:
 *   - 접속할 서버가 진짜인지 "서버 지문"으로 확인합니다. (가짜 서버에 비밀번호와 파일을 보내지 않게)
 *   - 비밀번호는 로그에 남기지 않습니다.
 */
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "sftp", matchIfMissing = true)
class SftpFileStorage implements FileStoragePort, DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(SftpFileStorage.class);

    private final SftpProperties properties;
    private final SshClient sshClient;

    SftpFileStorage(SftpProperties properties) {
        this.properties = properties;
        this.sshClient = SshClient.setUpDefaultClient();
        this.sshClient.setServerKeyVerifier(this::isTrustedServer);
        this.sshClient.start();
    }

    /** 서버가 꺼질 때 SSH 클라이언트도 정리합니다. */
    @Override
    public void destroy() {
        sshClient.stop();
    }

    /** SFTP 는 클라이언트가 직접 올릴 수 없으므로 "API 서버로 보내라"고 알려줍니다. */
    @Override
    public UploadTarget prepareUpload(String folderPath, String fileName, String sha256Hex) {
        return UploadTarget.throughServer();
    }

    /** SFTP 는 파일 해시를 알려주지 않아서 sha256Hex 는 null 입니다. */
    @Override
    public Optional<StorageFileInfo> findFile(String folderPath, String fileName) {
        checkConfigured();
        String path = joinPath(remoteDirectory(folderPath), fileName);

        try (ClientSession session = openSession();
             SftpClient sftp = SftpClientFactory.instance().createSftpClient(session)) {
            if (!exists(sftp, path)) {
                return Optional.empty();
            }
            SftpClient.Attributes attributes = sftp.stat(path);
            return Optional.of(new StorageFileInfo(fileName, attributes.getSize(),
                    attributes.getModifyTime().toInstant(), null));
        } catch (IOException e) {
            throw new FileStorageException("파일 저장소(SFTP)에서 파일을 확인하지 못했습니다: " + e.getMessage(), e);
        }
    }

    @Override
    public Instant store(String folderPath, String fileName, InputStream content, Runnable checkBeforeReplace) {
        checkConfigured();

        String directory = remoteDirectory(folderPath);
        String finalPath = joinPath(directory, fileName);
        // 임시 이름: 점(.)으로 시작해서 목록에서 잘 안 보이고, 번호를 붙여 다른 업로드와 겹치지 않게
        String tempPath = joinPath(directory, "." + fileName + "." + UUID.randomUUID().toString().substring(0, 8) + ".uploading");

        try (ClientSession session = openSession();
             SftpClient sftp = SftpClientFactory.instance().createSftpClient(session)) {

            makeDirectories(sftp, directory);
            writeToTempFile(sftp, tempPath, content);
            runCheck(sftp, tempPath, checkBeforeReplace);
            replace(sftp, tempPath, finalPath);
            log.info("SFTP 저장 완료: {}", finalPath);
            return sftp.stat(finalPath).getModifyTime().toInstant();

        } catch (IOException e) {
            log.warn("SFTP 저장 실패: {} - {}", finalPath, e.getMessage());
            throw new FileStorageException("파일 저장소(SFTP)에 저장하지 못했습니다: " + e.getMessage(), e);
        }
    }

    // ───────── 내려받기, 지우기 ─────────

    /** SFTP 는 임시 내려받기 주소가 없어서 "API 서버에서 받아라"고 알려줍니다. */
    @Override
    public DownloadTarget prepareDownload(String folderPath, String fileName) {
        return DownloadTarget.throughServer();
    }

    /** SFTP 에서 읽는 대로 out 으로 흘려보냅니다. (큰 파일도 메모리에 다 올리지 않음) */
    @Override
    public void readFile(String folderPath, String fileName, OutputStream out) {
        checkConfigured();
        String path = joinPath(remoteDirectory(folderPath), fileName);

        try (ClientSession session = openSession();
             SftpClient sftp = SftpClientFactory.instance().createSftpClient(session);
             InputStream in = sftp.read(path)) {
            in.transferTo(out);
            log.debug("SFTP 읽기 완료: {}", path);
        } catch (IOException e) {
            log.warn("SFTP 읽기 실패: {} - {}", path, e.getMessage());
            throw new FileStorageException("파일 저장소(SFTP)에서 파일을 읽지 못했습니다: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteFile(String folderPath, String fileName) {
        checkConfigured();
        String path = joinPath(remoteDirectory(folderPath), fileName);

        try (ClientSession session = openSession();
             SftpClient sftp = SftpClientFactory.instance().createSftpClient(session)) {
            if (!exists(sftp, path)) {
                return; // 이미 없음
            }
            sftp.remove(path);
            log.info("SFTP 삭제 완료: {}", path);
        } catch (IOException e) {
            log.warn("SFTP 삭제 실패: {} - {}", path, e.getMessage());
            throw new FileStorageException("파일 저장소(SFTP)에서 파일을 지우지 못했습니다: " + e.getMessage(), e);
        }
    }

    // ───────── 저장소 훑기 (동기화) ─────────

    /**
     * 맨 위 폴더부터 시작해서, 폴더를 하나 읽을 때마다 하위 폴더를 "읽을 목록"에 넣습니다.
     * 목록이 빌 때까지 반복하면 모든 폴더를 한 번씩 읽게 됩니다.
     */
    @Override
    public void visitAllFolders(StorageFolderVisitor visitor) {
        checkConfigured();

        try (ClientSession session = openSession();
             SftpClient sftp = SftpClientFactory.instance().createSftpClient(session)) {

            Deque<String> foldersToRead = new ArrayDeque<>();
            foldersToRead.add(FolderPaths.ROOT);
            while (!foldersToRead.isEmpty()) {
                String folderPath = foldersToRead.poll();
                List<StorageFileInfo> files = readFolder(sftp, folderPath, foldersToRead);
                visitor.visit(folderPath, files);
            }

        } catch (IOException e) {
            log.warn("SFTP 훑기 실패: {}", e.getMessage());
            throw new FileStorageException("파일 저장소(SFTP)를 읽지 못했습니다: " + e.getMessage(), e);
        }
    }

    /** 폴더 하나를 읽어서 파일 목록을 돌려주고, 하위 폴더는 foldersToRead 에 넣습니다. */
    private List<StorageFileInfo> readFolder(SftpClient sftp, String folderPath, Deque<String> foldersToRead)
            throws IOException {
        List<StorageFileInfo> files = new ArrayList<>();
        for (SftpClient.DirEntry entry : sftp.readDir(remoteDirectory(folderPath))) {
            String name = entry.getFilename();
            SftpClient.Attributes attributes = entry.getAttributes();
            if (shouldSkip(name)) {
                continue;
            }
            if (attributes.isDirectory()) {
                foldersToRead.add(FolderPaths.child(folderPath, name));
            } else if (attributes.isRegularFile()) {
                files.add(new StorageFileInfo(name, attributes.getSize(), attributes.getModifyTime().toInstant(), null));
            }
        }
        return files;
    }

    /**
     * 목록에 넣지 않는 것:
     *   .  ..         자기 자신, 상위 폴더
     *   .으로 시작     숨김 파일, 업로드 중인 임시 파일(.이름.xxxx.uploading)
     *   @로 시작       시놀로지 NAS 시스템 폴더 (@eaDir: 썸네일 등)
     *   #으로 시작     시놀로지 NAS 휴지통 (#recycle)
     */
    private static boolean shouldSkip(String name) {
        return name.startsWith(".") || name.startsWith("@") || name.startsWith("#");
    }

    // ───────── 저장 단계별 메서드 ─────────

    /** 1) 임시 이름으로 끝까지 받습니다. 중간에 끊기면 임시 파일을 지웁니다. */
    private void writeToTempFile(SftpClient sftp, String tempPath, InputStream content) throws IOException {
        try (OutputStream out = sftp.write(tempPath)) {
            content.transferTo(out);
        } catch (IOException e) {
            deleteQuietly(sftp, tempPath);
            throw e;
        }
    }

    /** 2) 검사(해시 확인 등)를 합니다. 실패하면 임시 파일을 지우고 그 예외를 그대로 던집니다. */
    private void runCheck(SftpClient sftp, String tempPath, Runnable checkBeforeReplace) {
        try {
            checkBeforeReplace.run();
        } catch (RuntimeException e) {
            deleteQuietly(sftp, tempPath);
            throw e;
        }
    }

    /** 3) 진짜 이름으로 바꿉니다. 같은 이름 파일이 이미 있으면 지우고 바꿉니다. (덮어쓰기) */
    private void replace(SftpClient sftp, String tempPath, String finalPath) throws IOException {
        if (exists(sftp, finalPath)) {
            sftp.remove(finalPath);
        }
        sftp.rename(tempPath, finalPath);
    }

    // ───────── 접속 ─────────

    /** 접속에 꼭 필요한 설정이 비어 있으면, 접속을 시도하기 전에 알기 쉬운 오류를 냅니다. */
    private void checkConfigured() {
        if (isBlank(properties.host())) {
            throw new FileStorageException("SFTP 서버 설정이 없습니다. (app.sftp.host)");
        }
        if (isBlank(properties.username()) || isBlank(properties.password())) {
            throw new FileStorageException("SFTP 아이디 또는 비밀번호 설정이 없습니다. (app.sftp.username, app.sftp.password)");
        }
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    /** SFTP 서버에 접속하고 로그인합니다. */
    private ClientSession openSession() throws IOException {
        ClientSession session = sshClient
                .connect(properties.username(), properties.host(), properties.port())
                .verify(properties.timeout())
                .getSession();
        try {
            session.addPasswordIdentity(properties.password());
            session.auth().verify(properties.timeout());
            return session;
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

    // ───────── 경로, 폴더 도우미 ─────────

    /** 업로드 기록의 폴더(/images/banner)를 SFTP 서버 안의 폴더(basePath + /images/banner)로 바꿉니다. */
    private String remoteDirectory(String folderPath) {
        String base = properties.basePath();
        if (base == null) {
            base = "";
        }
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }

        if (!FolderPaths.ROOT.equals(folderPath)) {
            return base + folderPath;
        }
        if (base.isEmpty()) {
            return FolderPaths.ROOT;
        }
        return base;
    }

    private static String joinPath(String directory, String fileName) {
        if (directory.endsWith("/")) {
            return directory + fileName;
        }
        return directory + "/" + fileName;
    }

    /** 폴더가 없으면 위에서부터 하나씩 만듭니다. 예: /images/banner → /images, /images/banner */
    private void makeDirectories(SftpClient sftp, String directory) throws IOException {
        String current = "";
        for (String part : directory.split("/")) {
            if (part.isEmpty()) {
                continue;
            }
            current = current + "/" + part;
            if (!exists(sftp, current)) {
                sftp.mkdir(current);
            }
        }
    }

    private boolean exists(SftpClient sftp, String path) throws IOException {
        try {
            sftp.stat(path);
            return true;
        } catch (SftpException e) {
            if (e.getStatus() == SftpConstants.SSH_FX_NO_SUCH_FILE) {
                return false;
            }
            throw e;
        }
    }

    /** 지우다 실패해도 원래 오류를 가리지 않도록, 로그만 남깁니다. */
    private void deleteQuietly(SftpClient sftp, String path) {
        try {
            sftp.remove(path);
        } catch (IOException e) {
            log.warn("SFTP 임시 파일을 지우지 못했습니다: {} - {}", path, e.getMessage());
        }
    }
}
