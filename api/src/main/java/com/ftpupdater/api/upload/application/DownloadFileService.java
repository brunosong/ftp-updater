package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.DownloadFileUseCase;
import com.ftpupdater.api.upload.application.port.in.Requester;
import com.ftpupdater.api.upload.application.port.in.StoredFileNotFoundException;
import com.ftpupdater.api.upload.application.port.out.FileStoragePort;
import com.ftpupdater.api.upload.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.SaveFileRecordPort;
import com.ftpupdater.api.upload.domain.FileAction;
import com.ftpupdater.api.upload.domain.FileRecord;
import com.ftpupdater.api.upload.domain.StoredFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.time.Instant;

/**
 * [유스케이스 구현] 파일 내려받기.
 *
 * 순서:
 *   1) 목록(DB)에 있는 파일인지 확인 (없으면 StoredFileNotFoundException)
 *   2) 저장소(SFTP)에서 읽어서 그대로 흘려보냄
 *   3) 끝까지 보냈으면 기록을 남김
 */
@Service
class DownloadFileService implements DownloadFileUseCase {

    private static final Logger log = LoggerFactory.getLogger(DownloadFileService.class);

    private final FileStoragePort fileStorage;
    private final LoadStoredFilePort loadStoredFilePort;
    private final SaveFileRecordPort saveRecordPort;

    DownloadFileService(FileStoragePort fileStorage, LoadStoredFilePort loadStoredFilePort,
                        SaveFileRecordPort saveRecordPort) {
        this.fileStorage = fileStorage;
        this.loadStoredFilePort = loadStoredFilePort;
        this.saveRecordPort = saveRecordPort;
    }

    @Override
    public StoredFile findFile(String folderPath, String fileName) {
        return loadStoredFilePort.findFile(folderPath, fileName)
                .orElseThrow(() -> new StoredFileNotFoundException(folderPath, fileName));
    }

    @Override
    public void download(Requester requester, String folderPath, String fileName, OutputStream out) {
        // 1) 목록에 있는지
        StoredFile file = findFile(folderPath, fileName);

        // 2) 저장소에서 읽어서 보내기
        fileStorage.read(folderPath, fileName, out);

        // 3) 기록
        FileRecord record = FileRecord.create(requester.username(), requester.displayName(), FileAction.DOWNLOAD,
                folderPath, fileName, file.fileSize(), requester.clientIp(), requester.clientVersion(), Instant.now());
        FileRecord saved = saveRecordPort.save(record);

        log.info("내려받기 #{}: {} ← {}/{}", saved.id(), requester.username(), folderPath, fileName);
    }
}
