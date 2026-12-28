package com.ftpupdater.api.upload.adapter.out.ftp;

import com.ftpupdater.api.file.FileStorageException;
import com.ftpupdater.api.file.StorageFileState;
import com.ftpupdater.api.file.StorageFileStatePort;
import com.ftpupdater.api.upload.application.port.out.FtpDirectUploadPort;
import com.ftpupdater.api.upload.domain.FtpConnection;
import com.ftpupdater.api.upload.domain.PendingFtpUpload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * [출력 어댑터] 앱이 업체 FTP 로 직접 올릴 수 있게 접속 정보를 주고, 들어왔는지는 저장소(S3)에 물어봅니다.
 * app.ftp.enabled 와 app.ftp.direct-from-client 가 모두 true 일 때만 만들어집니다.
 */
@Component
@ConditionalOnProperty(prefix = "app.ftp", name = {"enabled", "direct-from-client"}, havingValue = "true")
class FtpClientDirectUpload implements FtpDirectUploadPort {

    private static final Logger log = LoggerFactory.getLogger(FtpClientDirectUpload.class);

    private final FtpProperties properties;
    private final StorageFileStatePort storageFileStatePort;

    FtpClientDirectUpload(FtpProperties properties, StorageFileStatePort storageFileStatePort) {
        this.properties = properties;
        this.storageFileStatePort = storageFileStatePort;
        log.info("트랜스코딩 파일은 앱이 업체 FTP 로 직접 올립니다. (로그인한 사람에게 접속 정보를 내려줌)");
    }

    @Override
    public FtpConnection connection() {
        return new FtpConnection(properties.host(), properties.port(), properties.username(), properties.password());
    }

    @Override
    public String ftpFolder(String folderPath) {
        return properties.remoteDirectory(folderPath);
    }

    @Override
    public Optional<StorageFileState> findState(String folderPath, String fileName) {
        return storageFileStatePort.findState(folderPath, fileName);
    }

    @Override
    public Optional<StorageFileState> waitForArrival(PendingFtpUpload pending) {
        for (int i = 0; i < properties.resultCheckCount(); i++) {
            Optional<StorageFileState> stateNow = findState(pending.folderPath(), pending.fileName());
            if (pending.hasArrived(stateNow)) {
                return stateNow;
            }
            sleepBeforeNextCheck();
        }
        return Optional.empty();
    }

    private void sleepBeforeNextCheck() {
        try {
            Thread.sleep(properties.resultCheckInterval());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FileStorageException("저장소 확인이 중단되었습니다.", e);
        }
    }
}
