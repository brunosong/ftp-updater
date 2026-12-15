package com.ftpupdater.api.upload.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 업로드 기록의 업무 규칙 검사. 스프링 없이 순수 자바로만 돌아가서 빠릅니다.
 */
class UploadRecordTest {

    private static final Instant START_TIME = Instant.parse("2026-12-15T05:00:00Z");
    private static final Instant END_TIME = Instant.parse("2026-12-15T05:00:10Z");

    private UploadRecord newRecordBy(String username) {
        return UploadRecord.start(username, "홍길동", "banner.jpg", 1024, "a".repeat(64), "/images",
                UploadAction.NEW, "127.0.0.1", "1.0.0", START_TIME);
    }

    @Test
    void 새_기록은_업로드_중_상태로_시작한다() {
        UploadRecord record = newRecordBy("hong");

        assertThat(record.getStatus()).isEqualTo(UploadStatus.UPLOADING);
        assertThat(record.getStartedAt()).isEqualTo(START_TIME);
        assertThat(record.getFinishedAt()).isNull();
    }

    @Test
    void 본인은_완료로_기록할_수_있다() {
        UploadRecord record = newRecordBy("hong");

        record.complete("hong", END_TIME);

        assertThat(record.getStatus()).isEqualTo(UploadStatus.COMPLETED);
        assertThat(record.getFinishedAt()).isEqualTo(END_TIME);
    }

    @Test
    void 실패로_기록하면_이유가_남는다() {
        UploadRecord record = newRecordBy("hong");

        record.fail("hong", "네트워크 끊김", END_TIME);

        assertThat(record.getStatus()).isEqualTo(UploadStatus.FAILED);
        assertThat(record.getFailReason()).isEqualTo("네트워크 끊김");
    }

    @Test
    void 다른_사람은_기록을_끝낼_수_없다() {
        UploadRecord record = newRecordBy("hong");

        assertThatThrownBy(() -> record.complete("kim", END_TIME))
                .isInstanceOf(NotUploadOwnerException.class);
        assertThat(record.getStatus()).isEqualTo(UploadStatus.UPLOADING);
    }

    @Test
    void 이미_끝난_기록은_바꿀_수_없다() {
        UploadRecord record = newRecordBy("hong");
        record.complete("hong", END_TIME);

        assertThatThrownBy(() -> record.fail("hong", "나중에 실패로 바꾸기", END_TIME))
                .isInstanceOf(UploadAlreadyFinishedException.class);
        assertThat(record.getStatus()).isEqualTo(UploadStatus.COMPLETED);
    }
}
