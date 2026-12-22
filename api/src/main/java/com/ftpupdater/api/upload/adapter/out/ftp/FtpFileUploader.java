package com.ftpupdater.api.upload.adapter.out.ftp;

import com.ftpupdater.api.upload.application.port.out.FileStorageException;
import com.ftpupdater.api.upload.application.port.out.RelayUploadPort;
import com.ftpupdater.api.upload.application.port.out.StorageBusyException;
import com.ftpupdater.api.upload.application.port.out.StorageFileState;
import com.ftpupdater.api.upload.application.port.out.StorageFileStatePort;
import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPReply;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * [출력 어댑터] 받은 파일을 업체 FTP 업로드 서버로 보냅니다. (Apache Commons Net 라이브러리 사용)
 * app.storage.upload-via 가 ftp 일 때만 만들어집니다.
 *
 * 순서:
 *   1) 사용자에게서 받는 파일을 이 서버의 디스크에 끝까지 받아 둡니다.
 *   2) 차례를 기다립니다. (동시에 보내는 수를 app.ftp.max-connections 로 제한)
 *   3) FTP 로 접속해서 폴더를 만들고 파일을 보냅니다.
 *   4) FTP 서버에 크기를 물어서 끝까지 갔는지 확인합니다.
 *   5) 3~4 가 실패로 끝나도 파일은 들어갔을 수 있어서, S3 에 직접 물어 확인합니다. (hasArrived)
 *   6) 디스크에 받아 둔 파일을 지웁니다.
 *
 * 왜 먼저 디스크에 받아 두나:
 *   - FTP 는 "접속이 끊김 = 파일 끝" 입니다. 사용자에게서 받는 대로 보내다가 사용자가 끊기면,
 *     FTP 서버는 잘린 파일을 완성된 파일로 알고 원래 파일을 덮어쓰고 트랜스코딩까지 합니다.
 *   - 느린 사용자가 올리는 동안 FTP 접속을 붙잡지 않습니다.
 *
 * 비밀번호는 로그에 남기지 않습니다.
 */
@Component
@ConditionalOnProperty(name = "app.storage.upload-via", havingValue = "ftp")
class FtpFileUploader implements RelayUploadPort {

    private static final Logger log = LoggerFactory.getLogger(FtpFileUploader.class);

    private static final String TEMP_FILE_SUFFIX = ".uploading";
    private static final Duration KEEP_LEFTOVER_FILES = Duration.ofDays(1);

    private final FtpProperties properties;
    private final StorageFileStatePort storageFileStatePort;
    private final Path tempFolder;
    private final Semaphore turns; // 동시에 보낼 수 있는 수만큼의 차례표

    FtpFileUploader(FtpProperties properties, StorageFileStatePort storageFileStatePort,
                    @Value("${app.storage.type}") String storageType) throws IOException {
        checkConfigured(properties, storageType);
        this.properties = properties;
        this.storageFileStatePort = storageFileStatePort;
        this.tempFolder = Files.createDirectories(Path.of(properties.tempFolder()));
        this.turns = new Semaphore(properties.maxConnections(), true); // true: 먼저 기다린 순서대로
        deleteLeftoverFiles();
        log.info("올리기는 FTP 로 보냅니다: {}:{}", properties.host(), properties.port());
    }

    /** 설정이 빠졌거나 맞지 않으면 서버가 켜질 때 바로 알려 줍니다. */
    private static void checkConfigured(FtpProperties properties, String storageType) {
        if (!"s3".equals(storageType)) {
            throw new IllegalStateException("FTP 로 올리기(app.storage.upload-via: ftp)는 app.storage.type 이 s3 일 때만 쓸 수 있습니다.");
        }
        if (isBlank(properties.host()) || isBlank(properties.username()) || isBlank(properties.password())) {
            throw new IllegalStateException("FTP 설정이 없습니다. (app.ftp.host, app.ftp.username, app.ftp.password)");
        }
    }

    // ═════════════════════════ 올리기 ═════════════════════════

    @Override
    public long save(String folderPath, String fileName, InputStream content) {
        String directory = remoteDirectory(folderPath);
        checkNoControlCharacter(directory + fileName);

        Path tempFile = null;
        try {
            tempFile = Files.createTempFile(tempFolder, "", TEMP_FILE_SUFFIX);
            Files.copy(content, tempFile, StandardCopyOption.REPLACE_EXISTING);
            sendAndConfirm(tempFile, folderPath, fileName);
            return Files.size(tempFile);
        } catch (IOException e) {
            log.warn("FTP 올리기 실패: {}/{} - {}", directory, fileName, e.getMessage());
            throw new FileStorageException("파일을 FTP 서버로 보내지 못했습니다: " + e.getMessage(), e);
        } finally {
            deleteQuietly(tempFile);
        }
    }

    /** 보냅니다. 보내다 실패했으면 저장소에 정말 들어갔는지 확인하고, 안 들어갔을 때만 실패로 봅니다. */
    private void sendAndConfirm(Path file, String folderPath, String fileName) throws IOException {
        try {
            sendWhenMyTurn(file, folderPath, fileName);
        } catch (ResultUnknownException e) {
            if (!hasArrived(folderPath, fileName, e.stateBefore, Files.size(file))) {
                throw e;
            }
            log.warn("FTP 는 실패로 끝났지만 저장소에 들어간 것을 확인해서 성공으로 봅니다: {}/{} - {}",
                    folderPath, fileName, e.getMessage());
        }
    }

    /** 차례를 기다렸다가 보냅니다. 기다려도 차례가 안 오면 StorageBusyException (→ 503) */
    private void sendWhenMyTurn(Path file, String folderPath, String fileName) throws IOException {
        if (!waitForTurn()) {
            throw new StorageBusyException("다른 파일을 보내는 중이라 FTP 서버를 쓸 수 없습니다. 잠시 후 다시 올려 주세요.");
        }
        try {
            send(file, folderPath, fileName);
        } finally {
            turns.release();
        }
    }

    private boolean waitForTurn() {
        try {
            return turns.tryAcquire(properties.waitTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * 접속 → 폴더 → 보내기 → 크기 확인. 접속은 파일마다 새로 엽니다.
     *
     * 임시 이름으로 보낸 뒤 이름을 바꾸는 방법은 쓰지 않습니다.
     * 업체가 "이름 바꾸기"를 보고도 트랜스코딩을 시작하는지 모르기 때문입니다. (docs/FTP 올리기 방식.md 의 알려진 한계)
     */
    private void send(Path file, String folderPath, String fileName) throws IOException {
        String directory = remoteDirectory(folderPath);
        FTPClient ftp = new FTPClient();
        try {
            connect(ftp);
            goToDirectory(ftp, directory);

            // 여기까지의 실패는 "아무것도 바뀌지 않음"이 확실합니다. 아래부터는 실패해도 파일이 들어갔을 수 있습니다.
            Optional<StorageFileState> stateBefore = storageFileStatePort.findState(folderPath, fileName);
            try {
                sendContent(ftp, file, fileName);
            } catch (IOException e) {
                throw new ResultUnknownException(e, stateBefore);
            }
            log.info("FTP 올리기 완료: {}/{} ({}바이트)", directory, fileName, Files.size(file));
        } finally {
            disconnectQuietly(ftp);
        }
    }

    /** 파일 내용을 보내고, 끝까지 갔는지 크기로 확인합니다. */
    private static void sendContent(FTPClient ftp, Path file, String fileName) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            if (!ftp.storeFile(fileName, in)) {
                throw refused("파일 보내기", ftp);
            }
        }
        checkSentSize(ftp, fileName, Files.size(file));
    }

    // ═════════════════════════ 실패했을 때: 정말 안 들어갔나 ═════════════════════════

    /** 파일을 보내기 시작한 뒤에 난 실패. 들어갔는지 아닌지 FTP 의 답만으로는 모릅니다. */
    private static class ResultUnknownException extends IOException {

        private final transient Optional<StorageFileState> stateBefore; // 보내기 직전 저장소의 상태 (없었으면 비어 있음)

        ResultUnknownException(IOException cause, Optional<StorageFileState> stateBefore) {
            super(cause.getMessage(), cause);
            this.stateBefore = stateBefore;
        }
    }

    /**
     * 저장소에 몇 번 물어서, 보내기 전과 달라졌고 크기가 맞으면 들어간 것으로 봅니다.
     *
     * "크기가 맞나"만 보면 안 됩니다. 원래 있던 파일의 크기가 우연히 같으면 들어가지 않았는데 들어갔다고 잘못 기록합니다.
     * 끝까지 확인되지 않거나 저장소에 물어보지 못하면 들어가지 않은 것으로 봅니다. (사용자에게 실패로 알림)
     */
    private boolean hasArrived(String folderPath, String fileName, Optional<StorageFileState> stateBefore, long expectedSize) {
        try {
            for (int i = 0; i < properties.resultCheckCount(); i++) {
                Optional<StorageFileState> now = storageFileStatePort.findState(folderPath, fileName);
                boolean changed = !now.equals(stateBefore);
                if (changed && now.isPresent() && now.get().fileSize() == expectedSize) {
                    return true;
                }
                Thread.sleep(properties.resultCheckInterval());
            }
        } catch (FileStorageException e) {
            log.warn("FTP 결과를 저장소에서 확인하지 못했습니다: {}/{} - {}", folderPath, fileName, e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return false;
    }

    // ═════════════════════════ FTP 접속 ═════════════════════════

    private void connect(FTPClient ftp) throws IOException {
        int timeoutMillis = (int) properties.timeout().toMillis();
        ftp.setControlEncoding(StandardCharsets.UTF_8.name()); // 한글 파일 이름. 접속하기 전에 정해야 함
        ftp.setConnectTimeout(timeoutMillis);
        ftp.setDefaultTimeout(timeoutMillis);
        ftp.setDataTimeout(properties.timeout());

        ftp.connect(properties.host(), properties.port());
        if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
            throw refused("접속", ftp);
        }
        if (!ftp.login(properties.username(), properties.password())) {
            throw refused("로그인", ftp);
        }
        // 파일이 가는 접속도 우리 쪽에서 엽니다. (기본값은 FTP 서버가 우리에게 접속하는 방식이라 방화벽에 막힘)
        ftp.enterLocalPassiveMode();
        // 바이너리로. (기본값인 글자 방식은 줄바꿈을 바꿔서 파일이 깨짐)
        if (!ftp.setFileType(FTP.BINARY_FILE_TYPE)) {
            throw refused("바이너리 방식 설정", ftp);
        }
    }

    /** 맨 위에서부터 한 칸씩 들어갑니다. 없는 폴더는 만듭니다. */
    private static void goToDirectory(FTPClient ftp, String directory) throws IOException {
        if (!ftp.changeWorkingDirectory("/")) {
            throw refused("맨 위 폴더 열기", ftp);
        }
        for (String part : directory.split("/")) {
            if (part.isEmpty() || ftp.changeWorkingDirectory(part)) {
                continue;
            }
            // 만들기의 실패는 보지 않습니다. 다른 업로드가 방금 같은 폴더를 만들었을 수 있어서, 들어가지는지로 판단합니다.
            ftp.makeDirectory(part);
            if (!ftp.changeWorkingDirectory(part)) {
                throw refused("폴더 만들기(" + part + ")", ftp);
            }
        }
    }

    /** FTP 서버에 크기를 물어 비교합니다. SIZE 명령을 모르는 서버면 "다 받았다"는 답(226)만 믿습니다. */
    private static void checkSentSize(FTPClient ftp, String fileName, long expectedSize) throws IOException {
        String sentSize = ftp.getSize(fileName);
        if (sentSize == null) {
            log.warn("FTP 서버가 크기를 알려 주지 않아 확인을 건너뜁니다: {}", ftp.getReplyString().trim());
            return;
        }
        if (Long.parseLong(sentSize.trim()) != expectedSize) {
            throw new IOException("보낸 크기(" + expectedSize + ")와 FTP 서버의 크기(" + sentSize.trim() + ")가 다릅니다.");
        }
    }

    // ═════════════════════════ 도우미 ═════════════════════════

    private static IOException refused(String work, FTPClient ftp) {
        return new IOException(work + "을(를) FTP 서버가 거절했습니다: " + ftp.getReplyString().trim());
    }

    /**
     * 줄바꿈 같은 제어 글자가 든 이름을 거절합니다.
     * FTP 명령은 한 줄에 하나라서, 이름에 줄바꿈이 있으면 뒷부분이 다른 명령(예: 지우기)으로 실행될 수 있습니다.
     */
    private static void checkNoControlCharacter(String path) {
        for (char letter : path.toCharArray()) {
            if (Character.isISOControl(letter)) {
                throw new FileStorageException("폴더나 파일 이름에 줄바꿈 같은 제어 글자를 쓸 수 없습니다.");
            }
        }
    }

    /** 프로그램의 폴더(/images) → FTP 서버의 폴더(basePath + /images) */
    private String remoteDirectory(String folderPath) {
        if (isBlank(properties.basePath())) {
            return folderPath;
        }
        return properties.basePath() + folderPath;
    }

    private static void disconnectQuietly(FTPClient ftp) {
        try {
            if (ftp.isConnected()) {
                ftp.disconnect();
            }
        } catch (IOException e) {
            log.debug("FTP 접속을 닫지 못했습니다: {}", e.getMessage());
        }
    }

    private static void deleteQuietly(Path file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            log.warn("받아 둔 임시 파일을 지우지 못했습니다: {} - {}", file, e.getMessage());
        }
    }

    /** 서버가 올리는 도중에 꺼지면 남는 임시 파일을, 다음에 켜질 때 지웁니다. (하루 넘은 것만) */
    private void deleteLeftoverFiles() throws IOException {
        Instant oldestToKeep = Instant.now().minus(KEEP_LEFTOVER_FILES);
        try (DirectoryStream<Path> files = Files.newDirectoryStream(tempFolder, "*" + TEMP_FILE_SUFFIX)) {
            for (Path file : files) {
                if (Files.getLastModifiedTime(file).toInstant().isBefore(oldestToKeep)) {
                    deleteQuietly(file);
                }
            }
        }
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
