package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.common.request.UploadMode;
import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.record.FileRecord;
import java.io.InputStream;

/**
 * [입력 포트] 파일 올리기.
 * 받은 내용을 저장소에 저장하고, 파일 목록(DB)을 고치고, 기록을 남깁니다.
 * 같은 폴더에 같은 이름의 파일이 있으면 덮어씁니다.
 */
public interface UploadFileUseCase {

    /** @return 남긴 기록 (action 이 NEW 또는 OVERWRITE) */
    FileRecord upload(Requester requester, UploadMode mode, String folderPath, String fileName, InputStream content);
}
