package com.ftpupdater.api.file.adapter.out.sftp;

import com.ftpupdater.api.file.FileStorageException;
import com.ftpupdater.api.file.StorageTargetExistsException;
import com.ftpupdater.api.file.FolderPaths;
import com.ftpupdater.api.file.application.port.out.FileStoragePort;
import org.apache.sshd.sftp.client.SftpClient;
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
import java.util.UUID;

/**
 * [출력 어댑터] 파일 저장소 포트(FileStoragePort)를 SFTP로 구현합니다. (Apache MINA SSHD 라이브러리 사용)
 *
 * 접속은 매번 새로 열지 않고 접속 보관함(SftpConnectionPool)에서 빌려 쓰고 돌려줍니다.
 * 메서드마다 모양이 같습니다:
 *   1) 접속 빌리기
 *   2) 작업
 *   3) 잘 끝났으면 돌려주고, 오류가 났으면 그 접속은 버림 (finally 에서 returnConnection)
 *
 * 비밀번호는 로그에 남기지 않습니다.
 *
 * app.storage.type 이 sftp 일 때(또는 설정이 없을 때) 만들어집니다. (s3 이면 S3FileStorage)
 */
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "sftp", matchIfMissing = true)
class SftpFileStorage implements FileStoragePort, DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(SftpFileStorage.class);

    private final SftpProperties properties;
    private final SftpConnectionPool pool;

    SftpFileStorage(SftpProperties properties) {
        this.properties = properties;
        this.pool = new SftpConnectionPool(properties);
    }

    /** 서버가 꺼질 때 열어 둔 접속을 모두 닫습니다. */
    @Override
    public void destroy() {
        pool.closeAll();
    }

    // ═════════════════════════ 저장 ═════════════════════════

    /**
     * 안전하게 저장하는 순서:
     *   1) 폴더가 없으면 만듭니다.
     *   2) "임시 이름"으로 끝까지 받습니다. (중간에 끊기면 임시 파일만 지우고, 원래 파일은 그대로)
     *   3) 진짜 이름으로 바꿉니다. 같은 이름 파일이 있으면 지우고 바꿉니다. (덮어쓰기)
     */
    @Override
    public long save(String folderPath, String fileName, InputStream content) {
        String directory = remoteDirectory(folderPath);
        String finalPath = joinPath(directory, fileName);
        // 임시 이름: 점(.)으로 시작해서 목록에서 잘 안 보이고, 번호를 붙여 다른 업로드와 겹치지 않게
        String tempPath = joinPath(directory, "." + fileName + "." + UUID.randomUUID().toString().substring(0, 8) + ".uploading");

        SftpConnection connection = borrowConnection();
        boolean succeeded = false;
        try {
            SftpClient sftp = connection.sftp();
            makeDirectories(sftp, directory);
            long fileSize = writeToTempFile(sftp, tempPath, content);
            replace(sftp, tempPath, finalPath);
            log.info("SFTP 저장 완료: {} ({}바이트)", finalPath, fileSize);
            succeeded = true;
            return fileSize;

        } catch (IOException e) {
            log.warn("SFTP 저장 실패: {} - {}", finalPath, e.getMessage());
            throw new FileStorageException("파일 저장소(SFTP)에 저장하지 못했습니다: " + e.getMessage(), e);
        } finally {
            returnConnection(connection, succeeded);
        }
    }

    /** 임시 이름으로 끝까지 받습니다. 중간에 끊기면 임시 파일을 지웁니다. 받은 바이트 수를 돌려줍니다. */
    private long writeToTempFile(SftpClient sftp, String tempPath, InputStream content) throws IOException {
        try (OutputStream out = sftp.write(tempPath)) {
            return content.transferTo(out);
        } catch (IOException e) {
            deleteQuietly(sftp, tempPath);
            throw e;
        }
    }

    /** 진짜 이름으로 바꿉니다. 같은 이름 파일이 이미 있으면 지우고 바꿉니다. */
    private void replace(SftpClient sftp, String tempPath, String finalPath) throws IOException {
        if (exists(sftp, finalPath)) {
            sftp.remove(finalPath);
        }
        sftp.rename(tempPath, finalPath);
    }

    // ═════════════════════════ 읽기 ═════════════════════════

    /** SFTP 에서 읽는 대로 out 으로 흘려보냅니다. (큰 파일도 메모리에 다 올리지 않음) */
    @Override
    public void read(String folderPath, String fileName, OutputStream out) {
        String path = joinPath(remoteDirectory(folderPath), fileName);

        SftpConnection connection = borrowConnection();
        boolean succeeded = false;
        try (InputStream in = connection.sftp().read(path)) {
            in.transferTo(out);
            log.debug("SFTP 읽기 완료: {}", path);
            succeeded = true;
        } catch (IOException e) {
            log.warn("SFTP 읽기 실패: {} - {}", path, e.getMessage());
            throw new FileStorageException("파일 저장소(SFTP)에서 파일을 읽지 못했습니다: " + e.getMessage(), e);
        } finally {
            returnConnection(connection, succeeded);
        }
    }

    // ═════════════════════════ 지우기 ═════════════════════════

    @Override
    public void delete(String folderPath, String fileName) {
        String path = joinPath(remoteDirectory(folderPath), fileName);

        SftpConnection connection = borrowConnection();
        boolean succeeded = false;
        try {
            SftpClient sftp = connection.sftp();
            if (exists(sftp, path)) {
                sftp.remove(path);
                log.info("SFTP 삭제 완료: {}", path);
            } else {
                log.warn("지우려는 파일이 SFTP 에 이미 없습니다: {}", path);
            }
            succeeded = true;
        } catch (IOException e) {
            log.warn("SFTP 삭제 실패: {} - {}", path, e.getMessage());
            throw new FileStorageException("파일 저장소(SFTP)에서 파일을 지우지 못했습니다: " + e.getMessage(), e);
        } finally {
            returnConnection(connection, succeeded);
        }
    }

    /** 파일이 저장소에 있는지 봅니다. */
    @Override
    public boolean exists(String folderPath, String fileName) {
        String path = joinPath(remoteDirectory(folderPath), fileName);

        SftpConnection connection = borrowConnection();
        boolean succeeded = false;
        try {
            boolean found = exists(connection.sftp(), path);
            succeeded = true;
            return found;
        } catch (IOException e) {
            throw new FileStorageException("파일 저장소(SFTP)에 파일이 있는지 확인하지 못했습니다: " + e.getMessage(), e);
        } finally {
            returnConnection(connection, succeeded);
        }
    }

    // ═════════════════════════ 옮기기 ═════════════════════════

    /**
     * 파일이나 폴더의 위치만 바꿉니다. (SFTP rename: 내용을 다시 복사하지 않아서 큰 폴더도 금방 끝남)
     * 옮겨 갈 폴더가 없으면 만들고, 같은 이름이 이미 있으면 덮어쓰지 않고 오류를 냅니다.
     */
    @Override
    public void move(String folderPath, String name, String targetFolderPath) {
        String fromPath = joinPath(remoteDirectory(folderPath), name);
        String targetDirectory = remoteDirectory(targetFolderPath);
        String toPath = joinPath(targetDirectory, name);

        SftpConnection connection = borrowConnection();
        boolean succeeded = false;
        try {
            SftpClient sftp = connection.sftp();
            makeDirectories(sftp, targetDirectory);
            if (exists(sftp, toPath)) {
                succeeded = true; // 접속은 멀쩡하므로 버리지 않음
                throw new StorageTargetExistsException(toPath);
            }
            sftp.rename(fromPath, toPath);
            log.info("SFTP 옮기기 완료: {} → {}", fromPath, toPath);
            succeeded = true;
        } catch (IOException e) {
            log.warn("SFTP 옮기기 실패: {} → {} - {}", fromPath, toPath, e.getMessage());
            throw new FileStorageException("파일 저장소(SFTP)에서 옮기지 못했습니다: " + e.getMessage(), e);
        } finally {
            returnConnection(connection, succeeded);
        }
    }

    /** SFTP 는 폴더 이름을 한 번에 바꾸므로 "일부만 옮겨진" 경우가 없습니다. 어느 자리에 있는지만 봅니다. */
    @Override
    public boolean continueFolderMove(String folderPath, String name, String targetFolderPath) {
        return !exists(folderPath, name) && exists(targetFolderPath, name);
    }

    // ═════════════════════════ 접속 빌리기 / 돌려주기 ═════════════════════════

    /**
     * 접속 보관함에서 접속을 빌립니다.
     * 설정이 비어 있으면 접속을 시도하기 전에 알기 쉬운 오류를 냅니다.
     * 다 쓰는 중이라 기다려도 차례가 안 오면 StorageBusyException (보관함이 던짐)
     */
    private SftpConnection borrowConnection() {
        checkConfigured();
        try {
            return pool.borrow();
        } catch (IOException e) {
            log.warn("SFTP 접속 실패: {}", e.getMessage());
            throw new FileStorageException("파일 저장소(SFTP)에 접속하지 못했습니다: " + e.getMessage(), e);
        }
    }

    /** 잘 끝났으면 보관함에 돌려주고, 오류가 났으면 그 접속은 버립니다. */
    private void returnConnection(SftpConnection connection, boolean succeeded) {
        if (succeeded) {
            pool.giveBack(connection);
        } else {
            pool.discard(connection);
        }
    }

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

    // ═════════════════════════ 경로, 폴더 도우미 ═════════════════════════

    /** 프로그램의 폴더(/images/banner)를 SFTP 서버 안의 폴더(basePath + /images/banner)로 바꿉니다. */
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
