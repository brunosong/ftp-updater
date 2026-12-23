package com.ftpupdater.api.record;

/**
 * [공개 입력 포트] 기록 남기기. 다른 모듈은 이 창구로만 기록을 남깁니다.
 *
 * 부르는 쪽이 트랜잭션 안이면 그 트랜잭션에 함께 묶입니다.
 * 예) 삭제: 목록에서 빼기와 기록이 모두 되거나 모두 안 됨
 */
public interface FileRecorder {

    /** 기록 한 줄을 남깁니다. @return 번호(id)가 붙은 기록 */
    FileRecord save(FileRecord record);
}
