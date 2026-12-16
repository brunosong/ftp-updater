package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.application.port.in.UploadSearchCondition;
import com.ftpupdater.api.upload.domain.UploadRecord;

import java.util.List;
import java.util.Optional;

/**
 * [출력 포트] 업로드 기록 읽기.
 * 실제로 DB에서 읽는 코드는 adapter/out/persistence 에 있습니다.
 */
public interface LoadUploadRecordPort {

    Optional<UploadRecord> findById(long uploadId);

    /**
     * 이 폴더에 이 이름으로 업로드가 성공해서 지금도 있는지 (있으면 이번 업로드는 "덮어씀").
     * 마지막으로 성공한 기록이 "삭제"면 없는 것으로 봅니다.
     */
    boolean existsCompletedUpload(String folderPath, String fileName);

    /** 조건에 맞는 기록을 최근 것부터 condition.size() 개까지 */
    List<UploadRecord> search(UploadSearchCondition condition);
}
