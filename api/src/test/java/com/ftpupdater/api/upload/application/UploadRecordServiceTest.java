package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.StartUploadCommand;
import com.ftpupdater.api.upload.application.port.in.UploadSearchCondition;
import com.ftpupdater.api.upload.application.port.out.LoadUploadRecordPort;
import com.ftpupdater.api.upload.application.port.out.SaveUploadRecordPort;
import com.ftpupdater.api.upload.domain.UploadRecord;
import com.ftpupdater.api.upload.domain.UploadStatus;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 유스케이스(UploadRecordService)만 따로 검사합니다. DB와 SFTP 대신 메모리에 저장하는 가짜를 씁니다.
 */
class UploadRecordServiceTest {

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
        UploadRecordService service = new UploadRecordService(records, records,
                (folderPath, fileName, content, check) -> {
                    throw new IllegalStateException("라이브러리 내부 오류 흉내");
                });

        UploadRecord started = service.start(new StartUploadCommand("hong", "홍길동", "a.jpg", 1,
                "a".repeat(64), "/images", "127.0.0.1", "1.0.0"));

        assertThatThrownBy(() -> service.uploadContent(started.getId(), "hong", new ByteArrayInputStream(new byte[]{1})))
                .isInstanceOf(IllegalStateException.class);

        UploadRecord after = records.findById(started.getId()).orElseThrow();
        assertThat(after.getStatus()).isEqualTo(UploadStatus.FAILED);
        assertThat(after.getFailReason()).contains("서버 오류");
    }
}
