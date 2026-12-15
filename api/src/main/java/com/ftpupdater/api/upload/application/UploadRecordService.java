package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.CompleteUploadUseCase;
import com.ftpupdater.api.upload.application.port.in.ContentMismatchException;
import com.ftpupdater.api.upload.application.port.in.FailUploadUseCase;
import com.ftpupdater.api.upload.application.port.in.SearchUploadRecordsUseCase;
import com.ftpupdater.api.upload.application.port.in.StartUploadCommand;
import com.ftpupdater.api.upload.application.port.in.StartUploadUseCase;
import com.ftpupdater.api.upload.application.port.in.StartedUpload;
import com.ftpupdater.api.upload.application.port.in.UploadContentUseCase;
import com.ftpupdater.api.upload.application.port.in.UploadRecordNotFoundException;
import com.ftpupdater.api.upload.application.port.in.UploadSearchCondition;
import com.ftpupdater.api.upload.application.port.in.UploadedFileNotFoundException;
import com.ftpupdater.api.upload.application.port.out.FileStorageException;
import com.ftpupdater.api.upload.application.port.out.FileStoragePort;
import com.ftpupdater.api.upload.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.SaveStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.LoadUploadRecordPort;
import com.ftpupdater.api.upload.application.port.out.SaveUploadRecordPort;
import com.ftpupdater.api.upload.application.port.out.StorageFileInfo;
import com.ftpupdater.api.upload.application.port.out.UploadTarget;
import com.ftpupdater.api.upload.domain.StoredFile;
import com.ftpupdater.api.upload.domain.UploadAction;
import com.ftpupdater.api.upload.domain.UploadRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

/**
 * [유스케이스 구현] 업로드 기록 남기기, 파일 저장, 기록 검색.
 *
 * 업로드 한 건의 흐름:
 *   1) start()  기록 생성 (상태: 업로드 중) + 파일을 보낼 곳을 알려줌
 *   2) 저장소 종류에 따라:
 *      - S3   : 클라이언트가 임시 업로드 주소로 저장소에 직접 올리고 → complete()
 *               서버가 저장소에서 파일(크기, 해시)을 확인한 뒤 기록 완료
 *      - SFTP : 클라이언트가 API 서버로 보내면 → uploadContent()
 *               서버가 받아서 저장하고, 해시가 맞으면 기록 완료
 *   3) 완료되면 파일 목록(DB)에도 반영
 *   (클라이언트가 파일을 못 보내게 되면 fail() 로 실패를 알림)
 *
 * "언제"는 항상 서버 시각(Instant.now())을 씁니다. 사용자 PC 시계는 틀리거나 바뀔 수 있어서 믿지 않습니다.
 */
@Service
@Transactional
class UploadRecordService implements StartUploadUseCase, UploadContentUseCase, CompleteUploadUseCase,
        FailUploadUseCase, SearchUploadRecordsUseCase {

    private static final Logger log = LoggerFactory.getLogger(UploadRecordService.class);

    /** 검색 한 번에 돌려주는 최대 개수 (너무 많이 요청해서 서버가 느려지지 않게) */
    private static final int MAX_SEARCH_SIZE = 100;

    /**
     * 저장소가 해시를 알려주지 않을 때, "이번 업로드로 올라온 파일인지"를 수정 시각으로 봅니다.
     * 이 서버와 저장소의 시계가 조금 다를 수 있어서 그만큼 여유를 둡니다.
     */
    private static final Duration CLOCK_TOLERANCE = Duration.ofMinutes(5);

    private final LoadUploadRecordPort loadPort;
    private final SaveUploadRecordPort savePort;
    private final FileStoragePort fileStorage;
    private final LoadStoredFilePort loadStoredFilePort;
    private final SaveStoredFilePort saveStoredFilePort;

    UploadRecordService(LoadUploadRecordPort loadPort, SaveUploadRecordPort savePort, FileStoragePort fileStorage,
                        LoadStoredFilePort loadStoredFilePort, SaveStoredFilePort saveStoredFilePort) {
        this.loadPort = loadPort;
        this.savePort = savePort;
        this.fileStorage = fileStorage;
        this.loadStoredFilePort = loadStoredFilePort;
        this.saveStoredFilePort = saveStoredFilePort;
    }

    // ═════════════════════════ 1) 업로드 시작 ═════════════════════════

    @Override
    public StartedUpload start(StartUploadCommand command) {
        UploadAction action = decideAction(command.folderPath(), command.fileName());

        UploadRecord record = UploadRecord.start(
                command.username(), command.displayName(),
                command.fileName(), command.fileSize(), command.fileHash(), command.folderPath(),
                action, command.clientIp(), command.clientVersion(),
                Instant.now());
        UploadRecord saved = savePort.save(record);

        log.info("업로드 시작 #{}: {} → {}/{} ({}, {}바이트)", saved.getId(), saved.getUsername(),
                saved.getFolderPath(), saved.getFileName(), action, saved.getFileSize());

        UploadTarget target = fileStorage.prepareUpload(saved.getFolderPath(), saved.getFileName(), saved.getFileHash());
        return new StartedUpload(saved, target);
    }

    /**
     * 같은 이름 파일이 이미 있으면 "덮어씀", 없으면 "새로 올림".
     *   - 파일 목록(DB)에 있음      : 저장소에 실제로 있는 파일 (이 프로그램 전부터 있던 파일 포함)
     *   - 성공한 업로드 기록이 있음 : 목록을 아직 동기화하지 않았어도 놓치지 않게
     */
    private UploadAction decideAction(String folderPath, String fileName) {
        if (loadStoredFilePort.existsFile(folderPath, fileName)) {
            return UploadAction.OVERWRITE;
        }
        if (loadPort.existsCompletedUpload(folderPath, fileName)) {
            return UploadAction.OVERWRITE;
        }
        return UploadAction.NEW;
    }

    // ═════════════════════════ 2-1) S3: 직접 올린 뒤 확인 ═════════════════════════

    /**
     * 클라이언트가 "다 올렸어요" 하면, 저장소에서 파일을 직접 확인합니다.
     *   - 파일이 있는지
     *   - 크기가 시작 때 알린 크기와 같은지
     *   - 해시가 같은지 (저장소가 해시를 알려줄 때) / 이번에 올라온 파일인지 (해시를 모를 때 수정 시각으로)
     * 하나라도 아니면 기록을 "실패"로 남기고 오류를 냅니다.
     */
    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public UploadRecord complete(long uploadId, String requesterUsername) {
        UploadRecord record = findRecord(uploadId);
        record.checkCanReceiveContent(requesterUsername); // 본인, 아직 안 끝난 기록인지

        StorageFileInfo stored;
        try {
            stored = checkUploadedFile(record);
        } catch (UploadedFileNotFoundException | ContentMismatchException | FileStorageException e) {
            markFailed(record, requesterUsername, e.getMessage());
            throw e;
        }

        record.complete(requesterUsername, Instant.now());
        UploadRecord saved = savePort.save(record);
        log.info("업로드 완료 #{} (저장소 확인): {}/{}", uploadId, saved.getFolderPath(), saved.getFileName());

        updateFileList(saved, stored.modifiedAt());
        return saved;
    }

    private StorageFileInfo checkUploadedFile(UploadRecord record) {
        Optional<StorageFileInfo> found = fileStorage.findFile(record.getFolderPath(), record.getFileName());
        if (found.isEmpty()) {
            throw new UploadedFileNotFoundException(record.getFolderPath(), record.getFileName());
        }

        StorageFileInfo stored = found.get();
        if (stored.size() != record.getFileSize()) {
            throw new ContentMismatchException(record.getFileSize(), stored.size());
        }

        if (stored.sha256Hex() != null) {
            if (!stored.sha256Hex().equals(record.getFileHash())) {
                throw new ContentMismatchException(record.getFileHash(), stored.sha256Hex());
            }
            return stored;
        }

        // 저장소가 해시를 모름: 업로드 시작 뒤에 바뀐 파일인지로 확인 (예전부터 있던 같은 크기 파일로 속지 않게)
        log.warn("저장소가 해시를 알려주지 않아 크기와 수정 시각으로만 확인합니다: {}/{}",
                record.getFolderPath(), record.getFileName());
        Instant earliest = record.getStartedAt().minus(CLOCK_TOLERANCE);
        if (stored.modifiedAt().isBefore(earliest)) {
            throw new UploadedFileNotFoundException(record.getFolderPath(), record.getFileName());
        }
        return stored;
    }

    // ═════════════════════════ 2-2) SFTP: 서버가 파일 받아서 저장 ═════════════════════════

    /**
     * 파일 전송은 오래 걸릴 수 있어서, 그동안 DB 트랜잭션을 잡고 있지 않습니다. (NOT_SUPPORTED)
     * 기록 저장(savePort.save)은 그때그때 따로 저장됩니다.
     */
    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public UploadRecord uploadContent(long uploadId, String requesterUsername, InputStream content) {
        UploadRecord record = findRecord(uploadId);
        record.checkCanReceiveContent(requesterUsername); // 본인, 아직 안 끝난 기록인지 (받기 전에 확인)

        // 받으면서 동시에 해시를 계산합니다. (파일을 한 번만 읽음)
        MessageDigest sha256 = newSha256();
        InputStream hashingContent = new DigestInputStream(content, sha256);

        log.info("파일 저장 시작 #{}: {}/{}", uploadId, record.getFolderPath(), record.getFileName());
        Instant modifiedAt;
        try {
            modifiedAt = fileStorage.store(record.getFolderPath(), record.getFileName(), hashingContent,
                    () -> checkSameHash(record, sha256));  // 진짜 이름으로 바꾸기 직전에 해시 확인
        } catch (ContentMismatchException | FileStorageException e) {
            markFailed(record, requesterUsername, e.getMessage());
            throw e;
        } catch (RuntimeException e) {
            // 예상하지 못한 오류여도 기록은 반드시 "실패"로 끝냅니다. ("업로드 중"으로 남아 있지 않게)
            markFailed(record, requesterUsername, "서버 오류로 저장하지 못했습니다. (" + e.getClass().getSimpleName() + ")");
            throw e;
        }

        record.complete(requesterUsername, Instant.now());
        UploadRecord saved = savePort.save(record);
        log.info("업로드 완료 #{}: {}/{}", uploadId, saved.getFolderPath(), saved.getFileName());

        updateFileList(saved, modifiedAt);
        return saved;
    }

    /**
     * 파일 목록(DB)에 "누가 올린 파일"인지와 함께 반영합니다.
     * 파일은 이미 저장소에 저장됐고 기록도 완료됐으므로, 여기서 실패해도 업로드를 실패로 만들지 않습니다.
     * (목록은 다음 동기화 때 맞춰집니다)
     */
    private void updateFileList(UploadRecord record, Instant modifiedAt) {
        try {
            saveStoredFilePort.saveFile(StoredFile.uploaded(record, modifiedAt));
        } catch (RuntimeException e) {
            log.error("파일 목록 반영 실패 #{}: {}/{} - 다음 동기화 때 맞춰집니다.",
                    record.getId(), record.getFolderPath(), record.getFileName(), e);
        }
    }

    /** 받은 내용의 해시가 시작 때 알린 해시와 같은지 확인합니다. 다르면 저장소가 임시 파일을 지웁니다. */
    private void checkSameHash(UploadRecord record, MessageDigest sha256) {
        String receivedHash = HexFormat.of().formatHex(sha256.digest());
        if (!receivedHash.equals(record.getFileHash())) {
            throw new ContentMismatchException(record.getFileHash(), receivedHash);
        }
    }

    private void markFailed(UploadRecord record, String requesterUsername, String reason) {
        record.fail(requesterUsername, reason, Instant.now());
        savePort.save(record);
        log.warn("업로드 실패 #{}: {}/{} - {}", record.getId(), record.getFolderPath(), record.getFileName(), reason);
    }

    private static MessageDigest newSha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 을 쓸 수 없습니다.", e); // 자바에 항상 있어서 실제로는 일어나지 않음
        }
    }

    // ═════════════════════════ 클라이언트가 알리는 실패 ═════════════════════════

    @Override
    public UploadRecord fail(long uploadId, String requesterUsername, String reason) {
        UploadRecord record = findRecord(uploadId);
        record.fail(requesterUsername, reason, Instant.now());
        UploadRecord saved = savePort.save(record);

        log.warn("업로드 실패 #{} (클라이언트 알림): {}/{} - {}", uploadId, saved.getFolderPath(), saved.getFileName(), reason);
        return saved;
    }

    private UploadRecord findRecord(long uploadId) {
        return loadPort.findById(uploadId).orElseThrow(() -> new UploadRecordNotFoundException(uploadId));
    }

    // ═════════════════════════ 기록 검색 ═════════════════════════

    @Override
    @Transactional(readOnly = true)
    public List<UploadRecord> search(UploadSearchCondition condition) {
        int size = condition.size();
        if (size < 1) {
            size = 1;
        }
        if (size > MAX_SEARCH_SIZE) {
            size = MAX_SEARCH_SIZE;
        }

        UploadSearchCondition limited = new UploadSearchCondition(
                condition.username(), condition.folderPath(), condition.fileName(),
                condition.from(), condition.to(), condition.beforeId(), size);
        return loadPort.search(limited);
    }
}
