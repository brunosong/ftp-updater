package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.domain.UploadRecord;

/**
 * [출력 포트] 업로드 기록 저장. 저장된 기록(번호가 붙은 것)을 돌려줍니다.
 */
public interface SaveUploadRecordPort {

    UploadRecord save(UploadRecord record);
}
