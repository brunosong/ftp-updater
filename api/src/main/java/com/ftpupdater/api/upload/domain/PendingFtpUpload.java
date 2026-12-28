package com.ftpupdater.api.upload.domain;

import com.ftpupdater.api.file.StorageFileState;

import java.time.Instant;
import java.util.Optional;

/**
 * 앱이 업체 FTP 로 직접 올리기를 시작했지만 아직 기록하지 않은 요청.
 *
 * FTP 는 진짜 자리에 바로 올라갑니다. 그래서 앱이 완료를 알리지 못해도 파일은 바뀌었을 수 있습니다.
 * 나중에 서버 혼자서도 기록할 수 있게, 기록에 넣을 값을 시작할 때 모두 적어 둡니다.
 *
 * @param uploadId      올리기 번호 (UUID)
 * @param username      시작한 사람의 아이디 (토큰에서). 완료도 이 사람만 할 수 있습니다.
 * @param displayName   이름 (토큰에서)
 * @param clientIp      접속 IP
 * @param clientVersion 프로그램 버전 (모르면 null)
 * @param folderPath    올릴 폴더
 * @param fileName      올릴 파일 이름
 * @param fileSize      앱이 알려 준 크기 (바이트)
 * @param stateBefore   보내기 전 저장소에 있던 파일의 상태. 없었으면 비어 있음
 * @param requestedAt   시작한 시각 (서버 시각)
 * @param expiresAt     이 시각까지 다 들어오지 않으면 정리
 */
public record PendingFtpUpload(String uploadId, String username, String displayName, String clientIp,
                               String clientVersion, String folderPath, String fileName, long fileSize,
                               Optional<StorageFileState> stateBefore, Instant requestedAt, Instant expiresAt) {

    /** 이 사람이 시작한 요청인가 */
    public boolean isStartedBy(String otherUsername) {
        return username.equals(otherUsername);
    }

    /** 기한이 지났나 */
    public boolean isExpiredAt(Instant now) {
        return !now.isBefore(expiresAt);
    }

    /** 보내기 전과 달라졌나 */
    public boolean isChanged(Optional<StorageFileState> stateNow) {
        return !stateNow.equals(stateBefore);
    }

    /**
     * 끝까지 들어왔나: 보내기 전과 달라졌고, 크기가 약속과 같음.
     * 크기만 보면 안 됩니다. 원래 있던 파일의 크기가 우연히 같으면 들어오지 않았는데 기록하게 됩니다.
     */
    public boolean hasArrived(Optional<StorageFileState> stateNow) {
        return isChanged(stateNow) && stateNow.isPresent() && stateNow.get().fileSize() == fileSize;
    }
}
