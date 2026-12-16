package com.ftpupdater.api.upload.domain;

import java.time.Instant;

/**
 * [도메인] 업로드 기록 한 건.
 * "누가 · 언제 · 무엇을 · 어디에 · 어떻게" 올렸는지와 그 결과를 담습니다.
 * 스프링, JPA, DB를 전혀 모르는 순수한 자바 클래스입니다.
 *
 * 파일을 지운 것도 같은 모양의 기록으로 남깁니다. (action 이 DELETE, 파일 해시는 빈 글자)
 *
 * 기록의 흐름:
 *   start() / startDelete() → 상태 UPLOADING (진행 중)
 *   complete()               → 상태 COMPLETED (성공)
 *   fail()                   → 상태 FAILED    (실패)
 * 한 번 끝난(COMPLETED/FAILED) 기록은 다시 바꿀 수 없습니다.
 */
public class UploadRecord {

    private final Long id;

    // 누가
    private final String username;
    private final String displayName;

    // 무엇을
    private final String fileName;
    private final long fileSize;
    private final String fileHash; // SHA-256 (같은 이름이라도 내용이 바뀌었는지 구분). 삭제 기록은 빈 글자

    // 어디에
    private final String folderPath;

    // 어떻게
    private final UploadAction action;
    private final String clientIp;
    private final String clientVersion;

    // 언제
    private final Instant startedAt;
    private Instant finishedAt;

    // 결과
    private UploadStatus status;
    private String failReason;

    private UploadRecord(Long id, String username, String displayName,
                         String fileName, long fileSize, String fileHash, String folderPath,
                         UploadAction action, String clientIp, String clientVersion,
                         Instant startedAt, Instant finishedAt, UploadStatus status, String failReason) {
        this.id = id;
        this.username = username;
        this.displayName = displayName;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.fileHash = fileHash;
        this.folderPath = folderPath;
        this.action = action;
        this.clientIp = clientIp;
        this.clientVersion = clientVersion;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.status = status;
        this.failReason = failReason;
    }

    /** 업로드를 시작하면서 새 기록을 만듭니다. (아직 저장 전이라 id 는 없습니다) */
    public static UploadRecord start(String username, String displayName,
                                     String fileName, long fileSize, String fileHash, String folderPath,
                                     UploadAction action, String clientIp, String clientVersion,
                                     Instant now) {
        return new UploadRecord(null, username, displayName, fileName, fileSize, fileHash, folderPath,
                action, clientIp, clientVersion, now, null, UploadStatus.UPLOADING, null);
    }

    /**
     * 파일을 지우기 시작하면서 새 기록을 만듭니다. (상태: 진행 중)
     * 지우기 "전에" 기록부터 남겨서, 지우다가 서버가 멈춰도 누가 지우려 했는지는 남게 합니다.
     * 지우는 파일의 내용(해시)은 알 수 없어서 빈 글자로 둡니다.
     */
    public static UploadRecord startDelete(String username, String displayName,
                                           String fileName, long fileSize, String folderPath,
                                           String clientIp, String clientVersion, Instant now) {
        return new UploadRecord(null, username, displayName, fileName, fileSize, "", folderPath,
                UploadAction.DELETE, clientIp, clientVersion, now, null, UploadStatus.UPLOADING, null);
    }

    /** DB에서 읽어온 값으로 기록을 다시 만듭니다. */
    public static UploadRecord restore(Long id, String username, String displayName,
                                       String fileName, long fileSize, String fileHash, String folderPath,
                                       UploadAction action, String clientIp, String clientVersion,
                                       Instant startedAt, Instant finishedAt, UploadStatus status, String failReason) {
        return new UploadRecord(id, username, displayName, fileName, fileSize, fileHash, folderPath,
                action, clientIp, clientVersion, startedAt, finishedAt, status, failReason);
    }

    /**
     * 파일 내용을 받기 전에 확인합니다. 기록을 끝낼 때와 같은 규칙(본인만, 아직 안 끝난 기록만)입니다.
     * 파일을 다 받은 뒤가 아니라 받기 "전에" 확인해서, 남의 기록에 파일을 보내는 일을 막습니다.
     */
    public void checkCanReceiveContent(String requesterUsername) {
        checkCanFinish(requesterUsername);
    }

    /** 성공으로 끝냅니다. */
    public void complete(String requesterUsername, Instant now) {
        checkCanFinish(requesterUsername);
        this.status = UploadStatus.COMPLETED;
        this.finishedAt = now;
    }

    /** 실패로 끝냅니다. 실패 이유도 함께 남깁니다. */
    public void fail(String requesterUsername, String reason, Instant now) {
        checkCanFinish(requesterUsername);
        this.status = UploadStatus.FAILED;
        this.failReason = reason;
        this.finishedAt = now;
    }

    /**
     * 업무 규칙:
     *  1) 기록을 끝낼 수 있는 사람은 업로드를 시작한 본인뿐입니다. (다른 사람이 결과를 바꾸면 기록을 믿을 수 없음)
     *  2) 이미 끝난 기록은 다시 바꿀 수 없습니다.
     */
    private void checkCanFinish(String requesterUsername) {
        if (!username.equals(requesterUsername)) {
            throw new NotUploadOwnerException();
        }
        if (status != UploadStatus.UPLOADING) {
            throw new UploadAlreadyFinishedException(status);
        }
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public String getFileName() { return fileName; }
    public long getFileSize() { return fileSize; }
    public String getFileHash() { return fileHash; }
    public String getFolderPath() { return folderPath; }
    public UploadAction getAction() { return action; }
    public String getClientIp() { return clientIp; }
    public String getClientVersion() { return clientVersion; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public UploadStatus getStatus() { return status; }
    public String getFailReason() { return failReason; }
}
