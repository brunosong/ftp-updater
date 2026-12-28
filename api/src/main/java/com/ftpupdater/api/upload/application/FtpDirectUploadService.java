package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.common.request.UploadMode;
import com.ftpupdater.api.file.StorageFileState;
import com.ftpupdater.api.permission.FolderAccess;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.upload.application.port.in.FtpDirectUploadUseCase;
import com.ftpupdater.api.upload.application.port.in.StartedFtpUpload;
import com.ftpupdater.api.upload.application.port.in.UploadModeNotSupportedException;
import com.ftpupdater.api.upload.application.port.in.UploadNotFoundException;
import com.ftpupdater.api.upload.application.port.in.UploadNotReceivedException;
import com.ftpupdater.api.upload.application.port.in.UploadNotYoursException;
import com.ftpupdater.api.upload.application.port.out.FtpDirectUploadPort;
import com.ftpupdater.api.upload.application.port.out.PendingFtpUploadPort;
import com.ftpupdater.api.upload.domain.FtpConnection;
import com.ftpupdater.api.upload.domain.PendingFtpUpload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * [유스케이스 구현] 트랜스코딩 파일을 앱이 업체 FTP 로 직접 올리기.
 *
 * 왜 서버를 거치지 않나: 서버(NCP)에서 업체로 나가는 트래픽에 요금이 붙고, 파일을 두 번 차례로 보내서 느립니다. (결정 D49)
 *
 * S3 직접 올리기(DirectUploadService)와 다른 점:
 *   S3 는 "받는 자리"에 올리고 서버가 진짜 자리로 옮기지만, FTP 는 진짜 자리에 바로 올라갑니다.
 *   서버가 거절해도 파일은 이미 바뀐 뒤입니다. 그래서 "막기"보다 "빠짐없이 기록하기"가 중요합니다.
 *
 * 기록이 맞게 남게 하는 장치:
 *   - 시작할 때 저장소의 상태를 적어 두고, 완료할 때 다시 봐서 정말 바뀌었는지 확인합니다. 앱의 말을 믿지 않습니다.
 *   - "누가"는 시작할 때의 토큰에서 꺼낸 값입니다.
 *   - 앱이 완료를 알리지 못하면 FtpUploadSettleService 가 나중에 찾아서 기록합니다.
 */
@Service
class FtpDirectUploadService implements FtpDirectUploadUseCase {

    private static final Logger log = LoggerFactory.getLogger(FtpDirectUploadService.class);

    /** 이 시간까지 다 들어오지 않으면 요청을 정리합니다. 아주 큰 동영상도 하루는 넘기지 않는다고 보고 넉넉히 둡니다. */
    static final Duration WAIT_FOR_COMPLETE = Duration.ofDays(2);

    private final Optional<FtpDirectUploadPort> ftpDirectUploadPort; // 설정을 켰을 때만 있음 (app.ftp.direct-from-client)
    private final PendingFtpUploadPort pendingFtpUploadPort;
    private final FtpUploadRecorder ftpUploadRecorder;
    private final FolderAccess folderAccess;

    FtpDirectUploadService(Optional<FtpDirectUploadPort> ftpDirectUploadPort, PendingFtpUploadPort pendingFtpUploadPort,
                           FtpUploadRecorder ftpUploadRecorder, FolderAccess folderAccess) {
        this.ftpDirectUploadPort = ftpDirectUploadPort;
        this.pendingFtpUploadPort = pendingFtpUploadPort;
        this.ftpUploadRecorder = ftpUploadRecorder;
        this.folderAccess = folderAccess;
    }

    @Override
    public Optional<FtpConnection> findConnection(Requester requester) {
        if (ftpDirectUploadPort.isEmpty()) {
            return Optional.empty();
        }
        if (!folderAccess.allowedFoldersOf(requester.username()).uploadModes().contains(UploadMode.TRANSCODING)) {
            return Optional.empty();
        }
        // 비밀번호가 샜을 때 누구에게 나갔는지 찾을 수 있게 남깁니다. (비밀번호는 남기지 않음)
        log.info("FTP 접속 정보를 내려줌: {} ({})", requester.username(), requester.clientIp());
        return Optional.of(ftpDirectUploadPort.get().connection());
    }

    @Override
    public StartedFtpUpload start(Requester requester, String folderPath, String fileName, long fileSize) {
        folderAccess.checkUpload(requester.username(), folderPath, UploadMode.TRANSCODING);
        FtpDirectUploadPort ftp = ftpDirectUploadPort.orElseThrow(UploadModeNotSupportedException::new);

        Optional<StorageFileState> stateBefore = ftp.findState(folderPath, fileName);
        String uploadId = UUID.randomUUID().toString();
        Instant now = Instant.now();
        pendingFtpUploadPort.save(new PendingFtpUpload(uploadId, requester.username(), requester.displayName(),
                requester.clientIp(), requester.clientVersion(), folderPath, fileName, fileSize, stateBefore,
                now, now.plus(WAIT_FOR_COMPLETE)));

        log.info("FTP 직접 올리기 시작 {}: {} → {}/{} ({}바이트)", uploadId, requester.username(),
                folderPath, fileName, fileSize);
        return new StartedFtpUpload(uploadId, ftp.ftpFolder(folderPath));
    }

    /**
     * 폴더 권한은 다시 확인하지 않습니다. 올리는 사이에 권한이 빠졌어도 파일은 이미 바뀌었으므로,
     * 거절하면 기록만 빠집니다.
     */
    @Override
    public FileRecord complete(Requester requester, String uploadId) {
        FtpDirectUploadPort ftp = ftpDirectUploadPort.orElseThrow(UploadModeNotSupportedException::new);
        PendingFtpUpload pending = pendingFtpUploadPort.find(uploadId)
                .orElseThrow(() -> new UploadNotFoundException(uploadId));
        if (!pending.isStartedBy(requester.username())) {
            log.warn("남의 FTP 올리기 완료 시도 {}: {} (시작한 사람 {})", uploadId, requester.username(), pending.username());
            throw new UploadNotYoursException(uploadId);
        }

        Optional<StorageFileState> arrived = ftp.waitForArrival(pending);
        if (arrived.isEmpty()) {
            // 요청은 남겨 둡니다. 늦게라도 들어오면 FtpUploadSettleService 가 기록합니다.
            log.warn("FTP 직접 올리기 확인 안 됨 {}: {} → {}/{} ({}바이트)", uploadId, pending.username(),
                    pending.folderPath(), pending.fileName(), pending.fileSize());
            throw new UploadNotReceivedException("파일이 저장소에 끝까지 들어온 것을 확인하지 못했습니다. 다시 올려 주세요.");
        }
        return ftpUploadRecorder.record(pending, arrived.get())
                .orElseThrow(() -> new UploadNotFoundException(uploadId)); // 같은 완료 요청이 먼저 처리됨
    }
}
