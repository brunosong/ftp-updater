package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.common.request.UploadMode;

import java.util.List;

/**
 * [입력 포트] 이 사람이 고를 수 있는 접속. 프로그램의 "접속" 고르기에 보여줍니다.
 */
public interface ListUploadModesUseCase {

    /** 서버에 설정되어 있고, 관리자가 허용한 것만. 올릴 권한이 없으면 빈 목록 */
    List<UploadMode> listFor(String username);
}
