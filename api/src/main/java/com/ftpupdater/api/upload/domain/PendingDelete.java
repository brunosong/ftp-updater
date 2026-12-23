package com.ftpupdater.api.upload.domain;

import com.ftpupdater.api.record.FileAction;
import com.ftpupdater.api.record.FileRecord;
import java.time.Instant;

/**
 * "지우겠다고 했지만 아직 기록까지 끝나지 않은" 파일 하나.
 * 저장소에서 지우기 전에 먼저 적어 두어서, 중간에 서버가 꺼져도 누가 지웠는지 잃어버리지 않습니다.
 *
 * @param deleteId      지우기 번호 (UUID)
 * @param username      지우는 사람의 아이디 (토큰에서)
 * @param displayName   지우는 사람의 이름
 * @param folderPath    지울 파일의 폴더
 * @param fileName      지울 파일 이름
 * @param fileSize      지울 파일 크기 (바이트)
 * @param clientIp      접속 IP
 * @param clientVersion 클라이언트 프로그램 버전 (모르면 null)
 * @param requestedAt   지우겠다고 한 시각 (서버 시각)
 */
public record PendingDelete(String deleteId, String username, String displayName, String folderPath, String fileName,
                            long fileSize, String clientIp, String clientVersion, Instant requestedAt) {

    /** 남길 기록. 시각은 지우겠다고 한 시각입니다. (나중에 마무리해도 실제로 지운 때와 거의 같게) */
    public FileRecord toRecord() {
        return FileRecord.create(username, displayName, FileAction.DELETE, folderPath, fileName, fileSize,
                clientIp, clientVersion, requestedAt);
    }
}
