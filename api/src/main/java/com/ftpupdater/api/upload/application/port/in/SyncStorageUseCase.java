package com.ftpupdater.api.upload.application.port.in;

/**
 * [입력 포트] 저장소(SFTP)와 서버 DB의 파일 목록 맞추기 (동기화).
 *
 * 저장소 전체를 한 번 훑어서:
 *   - DB에 없는 파일은 추가 (누가 올렸는지 기록 없음)
 *   - 크기·수정 시각이 다른 파일은 갱신하고 "기록 없이 바뀜"으로 표시
 *   - 저장소에서 사라진 파일·폴더는 목록에서 뺌
 * 처음 한 번(기존 파일 가져오기)과, 이 프로그램을 거치지 않은 변경을 찾을 때 씁니다.
 */
public interface SyncStorageUseCase {

    /** @throws SyncAlreadyRunningException 이미 누가 동기화 중일 때 */
    SyncResult syncWithStorage(String requestedBy);
}
