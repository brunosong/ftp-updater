package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.file.StorageFileState;
import com.ftpupdater.api.upload.domain.PendingFtpUpload;

import java.util.List;
import java.util.Optional;

/**
 * [출력 포트] 앱이 FTP 로 올리는 중인 요청(DB 의 pending_ftp_upload) 저장·읽기·지우기.
 */
public interface PendingFtpUploadPort {

    void save(PendingFtpUpload pending);

    Optional<PendingFtpUpload> find(String uploadId);

    /** 지웁니다. 지웠으면 true, 이미 없었으면 false. 동시에 두 번 와도 한 번만 true 라서 기록이 두 번 남지 않습니다. */
    boolean delete(String uploadId);

    /** 번호 순서로 afterUploadId 다음부터 limit 개. 처음에는 빈 글자("")를 넘깁니다. */
    List<PendingFtpUpload> findNext(String afterUploadId, int limit);

    /**
     * 같은 파일을 올리는 중인 다른 요청들의 "보내기 전 상태"를 recordedState 로 바꿉니다.
     * 이 상태는 이미 기록했으니, 다른 요청이 자기가 올린 것으로 착각하지 않게 하려는 것입니다.
     */
    void changeStateBefore(String folderPath, String fileName, StorageFileState recordedState);
}
