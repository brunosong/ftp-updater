package com.ftpupdater.api.file.application.port.in;

/**
 * [입력 포트] 모든 폴더의 파일 수를 실제로 세어 보고, 틀린 것을 고칩니다.
 */
public interface FixFileCountsUseCase {

    /** @return 고친 폴더 수 */
    int fixWrongCounts();
}
