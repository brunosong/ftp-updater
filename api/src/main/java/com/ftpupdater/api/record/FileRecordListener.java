package com.ftpupdater.api.record;

import java.util.List;

/**
 * [공개 출력 포트] 기록을 남긴 뒤에 알려 줄 곳. 이벤트 모듈(event)이 구현합니다.
 * 기록 모듈은 이벤트가 무엇인지 모르고, "이런 기록을 남겼다"고만 알려 줍니다.
 */
public interface FileRecordListener {

    /**
     * 기록과 같은 트랜잭션 안에서 부릅니다. 여기서 예외를 던지면 기록도 함께 취소됩니다.
     *
     * @param records 방금 남긴 기록들 (번호가 붙어 있음)
     */
    void afterSaved(List<FileRecord> records);
}
