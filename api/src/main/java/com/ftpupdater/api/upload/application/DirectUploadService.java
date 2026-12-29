package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.UploadModeNotSupportedException;
import com.ftpupdater.api.common.request.UploadMode;
import com.ftpupdater.api.permission.FolderAccess;
import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.file.DirectUploadPort;
import com.ftpupdater.api.file.DirectUploadTarget;
import com.ftpupdater.api.file.FileCatalog;
import com.ftpupdater.api.record.FileAction;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.upload.application.port.in.DirectUploadUseCase;
import com.ftpupdater.api.upload.application.port.in.FileTooLargeException;
import com.ftpupdater.api.upload.application.port.in.StartedUpload;
import com.ftpupdater.api.upload.application.port.in.UploadNotFoundException;
import com.ftpupdater.api.upload.application.port.in.UploadNotReceivedException;
import com.ftpupdater.api.upload.application.port.in.UploadNotYoursException;
import com.ftpupdater.api.upload.application.port.out.PendingUploadPort;
import com.ftpupdater.api.upload.application.port.out.RelayUploadPort;
import com.ftpupdater.api.upload.domain.FinishingUpload;
import com.ftpupdater.api.upload.domain.PendingUpload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

/**
 * [유스케이스 구현] 직접 올리기 (S3 허가증 주소).
 * 파일 내용은 앱 → 저장소로 바로 가고, 이 서버를 지나가지 않습니다. 서버는 허락·확인·기록만 합니다.
 *
 * 기록이 빠지지 않게 하는 장치:
 *   - 앱은 진짜 자리가 아니라 "받는 자리"에 올립니다. 진짜 자리로 옮기는 일은 서버만 합니다.
 *     → 앱이 완료를 알리지 않으면 진짜 파일은 바뀌지 않습니다. 기록 없이 파일이 바뀌는 길이 없습니다.
 *   - 진짜 자리로 옮기기 "전에" 누가 무엇을 올리는지 적어 둡니다. (마무리 중)
 *     → 중간에 서버가 꺼져도 DirectUploadFinishService 가 저장소를 보고 이어서 끝냅니다.
 *   - 앱의 "다 올렸어요" 를 믿지 않고, 저장소에 직접 물어서(크기) 확인합니다.
 *   - "누가"는 토큰에서, "언제"는 서버 시각입니다. 완료는 시작한 사람만 할 수 있습니다.
 *
 * 저장소가 SFTP 이면 DirectUploadPort 가 없습니다(Optional 이 비어 있음). 그때 start 는 "중계로 올리세요" 를 돌려줍니다.
 * 저장소가 S3 여도 트랜스코딩 접속이면 마찬가지입니다. 트랜스코딩은 업체 FTP 로 올린 파일만 되기 때문입니다.
 * 그래서 이 길로 끝까지 올라온 파일은 언제나 일반 접속입니다.
 */
@Service
class DirectUploadService implements DirectUploadUseCase {

    private static final Logger log = LoggerFactory.getLogger(DirectUploadService.class);

    /**
     * 한 번에 올릴 수 있는 크기: 5GB.
     * S3 는 PUT 한 번으로 받는 크기와 저장소 안에서 복사(받는 자리 → 진짜 자리) 한 번의 크기가 모두 5GB 까지입니다.
     * 더 큰 파일은 조각 올리기(멀티파트)가 필요합니다. (docs/파일-전송-구조.md 3-3, 다음 단계)
     */
    static final long MAX_FILE_SIZE = 5L * 1024 * 1024 * 1024;

    /**
     * 완료를 기다리는 시간. 지나면 정리합니다. (PendingUploadCleanupService)
     * 허가증 주소(15분)보다 훨씬 길게 둡니다. 주소는 "올리기를 시작할 수 있는 시간"이라서,
     * 느린 회선에서 큰 파일을 올리면 주소가 만료된 뒤에도 올리기가 이어질 수 있기 때문입니다.
     */
    static final Duration WAIT_FOR_COMPLETE = Duration.ofDays(1);

    private final Optional<DirectUploadPort> directUploadPort;
    private final Optional<RelayUploadPort> relayUploadPort;
    private final PendingUploadPort pendingUploadPort;
    private final FileCatalog fileCatalog;
    private final DirectUploadRecorder directUploadRecorder;
    private final FolderAccess folderAccess;

    DirectUploadService(Optional<DirectUploadPort> directUploadPort, Optional<RelayUploadPort> relayUploadPort,
                        PendingUploadPort pendingUploadPort, FileCatalog fileCatalog, DirectUploadRecorder directUploadRecorder,
                        FolderAccess folderAccess) {
        this.directUploadPort = directUploadPort;
        this.relayUploadPort = relayUploadPort;
        this.pendingUploadPort = pendingUploadPort;
        this.fileCatalog = fileCatalog;
        this.directUploadRecorder = directUploadRecorder;
        this.folderAccess = folderAccess;
    }

    // ═════════════════════════ 1) 시작: 주소 발급 ═════════════════════════

    @Override
    public StartedUpload start(Requester requester, UploadMode mode, String folderPath, String fileName, long fileSize) {
        folderAccess.checkUpload(requester.username(), folderPath, mode); // 중계로 보내라고 답할 때도 먼저
        if (mode == UploadMode.TRANSCODING) {
            if (relayUploadPort.isEmpty()) {
                throw new UploadModeNotSupportedException(); // 파일을 다 보낸 뒤가 아니라 시작할 때 알려 줌
            }
            return StartedUpload.relayOnly();
        }
        if (directUploadPort.isEmpty()) {
            return StartedUpload.relayOnly();
        }
        if (fileSize > MAX_FILE_SIZE) {
            throw new FileTooLargeException("한 번에 올릴 수 있는 크기(5GB)보다 큽니다: " + fileSize + "바이트");
        }

        String uploadId = UUID.randomUUID().toString();
        Instant now = Instant.now();
        pendingUploadPort.save(new PendingUpload(uploadId, requester.username(), folderPath, fileName,
                fileSize, now, now.plus(WAIT_FOR_COMPLETE)));

        DirectUploadTarget target = directUploadPort.get().createUploadTarget(uploadId, fileSize);

        // 주소는 열쇠라서 로그에 남기지 않습니다.
        log.info("직접 올리기 시작 {}: {} → {}/{} ({}바이트)", uploadId, requester.username(),
                folderPath, fileName, fileSize);
        return StartedUpload.direct(uploadId, target.uploadUrl(), target.expiresAt());
    }

    // ═════════════════════════ 3) 완료: 확인 → 옮기기 → 기록 ═════════════════════════

    /**
     * 순서:
     *   1) 요청이 있는지, 시작한 사람인지, 아직 올릴 권한이 있는지 확인 (올리는 사이에 관리자가 뺐을 수 있음)
     *   2) 저장소에 정말 올라왔는지, 크기가 맞는지 저장소에 직접 확인
     *   3) 요청을 "마무리 중"으로 바꾸고 기록에 넣을 값을 적음 (동시에 두 번 와도 한 번만 통과)
     *   4) 받는 자리 → 진짜 자리로 옮김
     *   5) 한 트랜잭션으로: 목록 고치기 + 기록 + 요청 지우기 (DirectUploadRecorder)
     *
     * 4) 나 5) 가 실패해도 요청은 "마무리 중"으로 남겨 둡니다. 저장소가 "실패"라고 답해도 사실은 옮겨졌을 수 있어서입니다.
     * 남은 것은 DirectUploadFinishService 가 저장소를 직접 보고 끝냅니다. (docs/올리기 마무리 방식.md)
     */
    @Override
    public FileRecord complete(Requester requester, String uploadId) {
        DirectUploadPort storage = directUploadPort.orElseThrow(() -> new UploadNotFoundException(uploadId));
        Instant now = Instant.now();

        // 1) 요청 확인
        PendingUpload pending = findPendingOrThrow(uploadId, now);
        if (!pending.isStartedBy(requester.username())) {
            log.warn("남의 올리기 완료 시도 {}: {} (시작한 사람 {})", uploadId, requester.username(), pending.username());
            throw new UploadNotYoursException(uploadId);
        }
        folderAccess.checkUpload(requester.username(), pending.folderPath(), UploadMode.NORMAL);

        // 2) 저장소에 직접 확인
        checkReceived(storage, pending);

        // 3) 마무리 중으로
        FileAction action = FileAction.NEW;
        if (fileCatalog.findFile(pending.folderPath(), pending.fileName()).isPresent()) {
            action = FileAction.OVERWRITE;
        }
        FinishingUpload finishing = new FinishingUpload(uploadId, requester.username(), requester.displayName(),
                requester.clientIp(), requester.clientVersion(), pending.folderPath(), pending.fileName(),
                pending.fileSize(), action, Instant.now());
        if (!pendingUploadPort.startFinishing(finishing)) {
            throw new UploadNotFoundException(uploadId); // 같은 완료 요청이 먼저 처리됨
        }

        // 4) 진짜 자리로
        storage.moveIntoPlace(uploadId, pending.folderPath(), pending.fileName());

        // 5) 목록, 기록
        return directUploadRecorder.record(finishing, true)
                .orElseThrow(() -> new UploadNotFoundException(uploadId)); // 너무 오래 걸려서 다른 쪽이 먼저 끝냄
    }

    /** 요청을 찾습니다. 없거나 기한이 지났으면 UploadNotFoundException */
    private PendingUpload findPendingOrThrow(String uploadId, Instant now) {
        Optional<PendingUpload> found = pendingUploadPort.find(uploadId);
        if (found.isEmpty() || found.get().isExpiredAt(now)) {
            throw new UploadNotFoundException(uploadId);
        }
        return found.get();
    }

    /**
     * 저장소의 받는 자리에 파일이 있고 크기가 맞는지 확인합니다.
     *   - 아직 없음: 요청은 그대로 둡니다. (앱이 올린 뒤 다시 완료를 알리면 됨)
     *   - 크기가 다름: 약속과 다른 파일이라 받는 자리의 파일과 요청을 지웁니다. (처음부터 다시)
     */
    private void checkReceived(DirectUploadPort storage, PendingUpload pending) {
        OptionalLong receivedSize = storage.findReceivedSize(pending.uploadId());
        if (receivedSize.isEmpty()) {
            throw new UploadNotReceivedException("저장소에 아직 파일이 올라오지 않았습니다. 다 올린 뒤에 완료를 알려 주세요.");
        }
        if (receivedSize.getAsLong() != pending.fileSize()) {
            log.warn("직접 올리기 크기 다름 {}: 알려 준 크기 {}, 올라온 크기 {}", pending.uploadId(),
                    pending.fileSize(), receivedSize.getAsLong());
            storage.deleteReceived(pending.uploadId());
            pendingUploadPort.delete(pending.uploadId());
            throw new UploadNotReceivedException("올라온 파일의 크기가 알려 준 크기와 다릅니다. 처음부터 다시 올려 주세요.");
        }
    }
}
