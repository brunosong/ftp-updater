package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.StartUploadCommand;
import com.ftpupdater.api.upload.application.port.in.UploadSearchCondition;
import com.ftpupdater.api.upload.application.port.out.DownloadTarget;
import com.ftpupdater.api.upload.application.port.out.FileStoragePort;
import com.ftpupdater.api.upload.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.LoadUploadRecordPort;
import com.ftpupdater.api.upload.application.port.out.SaveStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.StorageFileInfo;
import com.ftpupdater.api.upload.application.port.out.StorageFolderVisitor;
import com.ftpupdater.api.upload.application.port.out.UploadTarget;
import com.ftpupdater.api.upload.application.port.out.SaveUploadRecordPort;
import com.ftpupdater.api.upload.domain.StoredFile;
import com.ftpupdater.api.upload.domain.UploadRecord;
import com.ftpupdater.api.upload.domain.UploadStatus;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 유스케이스(UploadRecordService)만 따로 검사합니다. DB와 SFTP 대신 메모리에 저장하는 가짜를 씁니다.
 */
class UploadRecordServiceTest {

    /** 저장할 때 항상 예상하지 못한 오류를 내는 가짜 저장소 */
    private static class BrokenStorage implements FileStoragePort {
        @Override
        public UploadTarget prepareUpload(String folderPath, String fileName, String sha256Hex) {
            return UploadTarget.throughServer();
        }

        @Override
        public Optional<StorageFileInfo> findFile(String folderPath, String fileName) {
            return Optional.empty();
        }

        @Override
        public Instant store(String folderPath, String fileName, InputStream content, Runnable checkBeforeReplace) {
            throw new IllegalStateException("라이브러리 내부 오류 흉내");
        }

        @Override
        public void visitAllFolders(StorageFolderVisitor visitor) {
        }

        @Override
        public DownloadTarget prepareDownload(String folderPath, String fileName) {
            return DownloadTarget.throughServer();
        }

        @Override
        public void readFile(String folderPath, String fileName, OutputStream out) {
        }

        @Override
        public void deleteFile(String folderPath, String fileName) {
        }
    }

    /** 파일 목록: 비어 있고, 저장해도 아무 일도 안 하는 가짜 */
    private static class EmptyFileList implements LoadStoredFilePort, SaveStoredFilePort {
        @Override public List<String> findChildFolderPaths(String parentPath) { return List.of(); }
        @Override public Map<String, Long> countFilesByFolder(List<String> folderPaths) { return Map.of(); }
        @Override public Set<String> findFoldersHavingChildren(List<String> folderPaths) { return Set.of(); }
        @Override public List<StoredFile> findFiles(String folderPath, String afterName, int size) { return List.of(); }
        @Override public List<StoredFile> findAllFiles(String folderPath) { return List.of(); }
        @Override public boolean existsFile(String folderPath, String fileName) { return false; }
        @Override public List<String> findAllFolderPaths() { return List.of(); }
        @Override public void saveFile(StoredFile file) { }
        @Override public void deleteFile(String folderPath, String fileName) { }
        @Override public void saveFolder(String folderPath) { }
        @Override public int deleteFolder(String folderPath) { return 0; }
    }

    /** DB 대신 메모리(Map)에 저장하는 가짜 */
    private static class MemoryRecords implements LoadUploadRecordPort, SaveUploadRecordPort {
        private final Map<Long, UploadRecord> records = new HashMap<>();

        @Override
        public UploadRecord save(UploadRecord record) {
            Long id = record.getId();
            if (id == null) {
                id = (long) records.size() + 1;
            }
            UploadRecord saved = UploadRecord.restore(id, record.getUsername(), record.getDisplayName(),
                    record.getFileName(), record.getFileSize(), record.getFileHash(), record.getFolderPath(),
                    record.getAction(), record.getClientIp(), record.getClientVersion(),
                    record.getStartedAt(), record.getFinishedAt(), record.getStatus(), record.getFailReason());
            records.put(id, saved);
            return saved;
        }

        @Override
        public Optional<UploadRecord> findById(long uploadId) {
            return Optional.ofNullable(records.get(uploadId));
        }

        @Override
        public boolean existsCompletedUpload(String folderPath, String fileName) {
            return false;
        }

        @Override
        public List<UploadRecord> search(UploadSearchCondition condition) {
            return new ArrayList<>(records.values());
        }
    }

    @Test
    void 저장소에서_예상하지_못한_오류가_나도_기록은_실패로_끝난다() {
        MemoryRecords records = new MemoryRecords();
        EmptyFileList fileList = new EmptyFileList();
        UploadRecordService service = new UploadRecordService(records, records, new BrokenStorage(), fileList, fileList);

        UploadRecord started = service.start(new StartUploadCommand("hong", "홍길동", "a.jpg", 1,
                "a".repeat(64), "/images", "127.0.0.1", "1.0.0")).record();

        assertThatThrownBy(() -> service.uploadContent(started.getId(), "hong", new ByteArrayInputStream(new byte[]{1})))
                .isInstanceOf(IllegalStateException.class);

        UploadRecord after = records.findById(started.getId()).orElseThrow();
        assertThat(after.getStatus()).isEqualTo(UploadStatus.FAILED);
        assertThat(after.getFailReason()).contains("서버 오류");
    }
}
