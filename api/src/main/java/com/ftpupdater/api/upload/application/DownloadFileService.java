package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.DownloadFileUseCase;
import com.ftpupdater.api.upload.application.port.in.PreparedDownload;
import com.ftpupdater.api.upload.application.port.in.StoredFileNotFoundException;
import com.ftpupdater.api.upload.application.port.out.DownloadTarget;
import com.ftpupdater.api.upload.application.port.out.FileStoragePort;
import com.ftpupdater.api.upload.application.port.out.StorageFileInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.util.Optional;

/**
 * [유스케이스 구현] 파일 내려받기.
 *
 * 내려받기는 저장소의 파일을 바꾸지 않아서 기록 표(upload_record)에는 남기지 않고, 서버 로그에만 남깁니다.
 * DB를 쓰지 않으므로 트랜잭션도 없습니다.
 */
@Service
class DownloadFileService implements DownloadFileUseCase {

    private static final Logger log = LoggerFactory.getLogger(DownloadFileService.class);

    private final FileStoragePort fileStorage;

    DownloadFileService(FileStoragePort fileStorage) {
        this.fileStorage = fileStorage;
    }

    @Override
    public PreparedDownload prepareDownload(String username, String folderPath, String fileName) {
        StorageFileInfo file = findInStorage(folderPath, fileName);
        DownloadTarget target = fileStorage.prepareDownload(folderPath, fileName);

        log.info("내려받기: {} ← {}/{} ({}바이트)", username, folderPath, fileName, file.size());
        return new PreparedDownload(folderPath, fileName, file.size(), target);
    }

    @Override
    public long findFileSize(String folderPath, String fileName) {
        return findInStorage(folderPath, fileName).size();
    }

    @Override
    public void writeContent(String username, String folderPath, String fileName, OutputStream out) {
        log.debug("파일 보내기 시작: {} ← {}/{}", username, folderPath, fileName);
        fileStorage.readFile(folderPath, fileName, out);
    }

    /** 목록(DB)이 아니라 저장소에서 직접 확인합니다. (목록이 아직 동기화 전일 수 있어서) */
    private StorageFileInfo findInStorage(String folderPath, String fileName) {
        Optional<StorageFileInfo> found = fileStorage.findFile(folderPath, fileName);
        if (found.isEmpty()) {
            throw new StoredFileNotFoundException(folderPath, fileName);
        }
        return found.get();
    }
}
