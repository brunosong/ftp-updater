package com.ftpupdater.api.record;

import java.util.List;

/**
 * [공개 입력 포트] 기록 남기기. 다른 모듈은 이 창구로만 기록을 남깁니다.
 *
 * 남긴 기록에 맞는 이벤트도 같은 트랜잭션에서 등록합니다. (FileRecordListener) 그래서 기록만 있고 이벤트가 빠지는 일이 없습니다.
 * 부르는 쪽이 트랜잭션 안이면 그 트랜잭션에 함께 묶입니다.
 * 예) 삭제: 목록에서 빼기와 기록이 모두 되거나 모두 안 됨
 */
public interface FileRecorder {

    /** 기록 한 줄을 남깁니다. @return 번호(id)가 붙은 기록 */
    FileRecord save(FileRecord record);

    /**
     * 기록 여러 줄을 한꺼번에 남깁니다. 모두 남거나 하나도 안 남습니다. (폴더를 옮길 때 파일마다 한 줄)
     * 한 줄씩 save 를 부르는 것보다 이벤트를 묶어서 등록할 수 있어 빠릅니다.
     */
    void saveAll(List<FileRecord> records);
}
