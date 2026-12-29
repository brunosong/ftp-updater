package com.ftpupdater.api.event.domain;

import java.time.Instant;

/**
 * 워커가 보내려고 가져온 이벤트 하나.
 *
 * @param id              event_waiting 의 번호
 * @param eventId         받는 쪽이 두 번 온 것을 거르는 번호 (UUID)
 * @param targetId        보낼 곳 번호
 * @param action          작업 (NEW, OVERWRITE, MOVE, DELETE)
 * @param folderPath      파일이 있는 폴더. 옮겼으면 새 폴더
 * @param fromFolderPath  옮겼을 때만: 이전 폴더 (아니면 null)
 * @param fileName        파일 이름
 * @param fileSize        파일 크기 (바이트)
 * @param username        한 사람의 아이디
 * @param displayName     한 사람의 이름
 * @param recordedAt      일어난 시각
 * @param attemptCount    몇 번째 보내는 것인가 (처음이면 1)
 * @param firstAttemptAt  처음 보내 본 시각
 */
public record WaitingEvent(long id, String eventId, long targetId, String action, String folderPath, String fromFolderPath,
                           String fileName, long fileSize, String username, String displayName, Instant recordedAt,
                           int attemptCount, Instant firstAttemptAt) {
}
