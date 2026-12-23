package com.ftpupdater.api.download.application;

import com.ftpupdater.api.permission.FolderAction;
import com.ftpupdater.api.permission.FolderAccess;
import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.file.DirectDownloadPort;
import com.ftpupdater.api.file.DirectDownloadTarget;
import com.ftpupdater.api.file.FileCatalog;
import com.ftpupdater.api.file.StorageContentPort;
import com.ftpupdater.api.file.StoredFile;
import com.ftpupdater.api.file.StoredFileNotFoundException;
import com.ftpupdater.api.record.FileAction;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.FileRecorder;
import com.ftpupdater.api.download.application.port.in.DownloadFileUseCase;
import com.ftpupdater.api.download.application.port.in.StartedDownload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.time.Instant;
import java.util.Optional;

/**
 * [유스케이스 구현] 파일 내려받기.
 *
 * 직접 (S3, startDirect): 파일 내용이 이 서버를 지나가지 않습니다.
 *   1) 받을 권한이 있는지, 목록(DB)에 있는 파일인지 확인 (없으면 StoredFileNotFoundException. 목록에 없는 파일의 주소는 만들지 않음)
 *   2) 그 파일 하나를 GET 할 수 있는 허가증 주소를 만듦 (짧게, 기본 5분)
 *   3) 주소를 내주는 이 순간에 기록을 남김
 *      왜 이때인가: 주소는 이 서버만 만들 수 있으니, "주소를 받은 사람" = "받을 수 있게 된 사람"입니다.
 *      앱이 다 받은 뒤 알려 주기를 기다리면, 앱이 알리지 않을 때 기록이 빠집니다. 기록이 빠지는 것보다
 *      "받기 시작했지만 끝까지 받았는지는 모름"이 낫습니다.
 *
 * 중계 (SFTP 또는 예전 앱, download):
 *   1) 권한이 있는지, 목록에 있는지 확인  2) 저장소에서 읽어서 그대로 흘려보냄  3) 끝까지 보냈으면 기록
 */
@Service
class DownloadFileService implements DownloadFileUseCase {

    private static final Logger log = LoggerFactory.getLogger(DownloadFileService.class);

    private final StorageContentPort storageContent;
    private final Optional<DirectDownloadPort> directDownloadPort; // 저장소가 SFTP 이면 비어 있음
    private final FileCatalog fileCatalog;
    private final FileRecorder fileRecorder;
    private final FolderAccess folderAccess;

    DownloadFileService(StorageContentPort storageContent, Optional<DirectDownloadPort> directDownloadPort,
                        FileCatalog fileCatalog, FileRecorder fileRecorder, FolderAccess folderAccess) {
        this.storageContent = storageContent;
        this.directDownloadPort = directDownloadPort;
        this.fileCatalog = fileCatalog;
        this.fileRecorder = fileRecorder;
        this.folderAccess = folderAccess;
    }

    @Override
    public StoredFile findFile(Requester requester, String folderPath, String fileName) {
        folderAccess.check(requester.username(), folderPath, FolderAction.VIEW);
        return fileCatalog.findFile(folderPath, fileName)
                .orElseThrow(() -> new StoredFileNotFoundException(folderPath, fileName));
    }

    @Override
    public void download(Requester requester, String folderPath, String fileName, OutputStream out) {
        // 1) 권한이 있는지, 목록에 있는지
        StoredFile file = findFile(requester, folderPath, fileName);

        // 2) 저장소에서 읽어서 보내기
        storageContent.read(folderPath, fileName, out);

        // 3) 기록
        FileRecord saved = saveDownloadRecord(requester, file);
        log.info("내려받기 #{}: {} ← {}/{}", saved.id(), requester.username(), folderPath, fileName);
    }

    @Override
    public StartedDownload startDirect(Requester requester, String folderPath, String fileName) {
        // 1) 권한이 있는지, 목록에 있는지 (SFTP 여도 먼저 확인해서, 없는 파일이면 바로 404)
        StoredFile file = findFile(requester, folderPath, fileName);
        if (directDownloadPort.isEmpty()) {
            return StartedDownload.relayOnly(file.fileSize()); // 기록은 앱이 중계로 받을 때
        }

        // 2) 주소 만들기
        DirectDownloadTarget target = directDownloadPort.get().createDownloadTarget(folderPath, fileName);

        // 3) 기록 (주소를 내주는 지금)
        FileRecord saved = saveDownloadRecord(requester, file);

        // 주소는 열쇠라서 로그에 남기지 않습니다.
        log.info("직접 내려받기 #{}: {} ← {}/{}", saved.id(), requester.username(), folderPath, fileName);
        return StartedDownload.direct(target.downloadUrl(), target.expiresAt(), file.fileSize());
    }

    /** 내려받기 기록. "누가"는 토큰에서 꺼낸 값, "언제"는 서버 시각 */
    private FileRecord saveDownloadRecord(Requester requester, StoredFile file) {
        FileRecord record = FileRecord.create(requester.username(), requester.displayName(), FileAction.DOWNLOAD,
                file.folderPath(), file.fileName(), file.fileSize(), requester.clientIp(), requester.clientVersion(),
                Instant.now());
        return fileRecorder.save(record);
    }
}
