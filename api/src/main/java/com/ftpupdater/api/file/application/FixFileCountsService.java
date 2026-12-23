package com.ftpupdater.api.file.application;

import com.ftpupdater.api.file.application.port.in.FixFileCountsUseCase;
import com.ftpupdater.api.file.application.port.out.FileCountPort;
import com.ftpupdater.api.file.application.port.out.FileCountPort.FileCountCheck;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * [유스케이스 구현] 폴더마다 적어 둔 파일 수 바로잡기.
 *
 * 파일 수는 파일 목록과 같은 트랜잭션에서 바꾸므로 보통은 어긋나지 않습니다.
 * DB 를 직접 고쳤거나 예전 버전 서버로 올린 경우를 위한 안전장치입니다. 틀린 것이 나오면 로그에 남아서 알 수 있습니다.
 */
@Service
class FixFileCountsService implements FixFileCountsUseCase {

    private static final Logger log = LoggerFactory.getLogger(FixFileCountsService.class);

    /** 한 번에 볼 폴더 수. 폴더가 많아도 메모리에 다 올리지 않습니다. */
    private static final int BATCH_SIZE = 500;

    private final FileCountPort fileCountPort;

    FixFileCountsService(FileCountPort fileCountPort) {
        this.fileCountPort = fileCountPort;
    }

    @Override
    public int fixWrongCounts() {
        int fixedCount = 0;
        String lastPath = "";
        List<FileCountCheck> checks = fileCountPort.compareFileCounts(lastPath, BATCH_SIZE);
        while (!checks.isEmpty()) {
            for (FileCountCheck check : checks) {
                if (check.isWrong()) {
                    log.warn("폴더의 파일 수가 틀려서 다시 셉니다: {} (적어 둔 수 {}, 실제 {})",
                            check.folderPath(), check.savedCount(), check.realCount());
                    fileCountPort.recountFiles(check.folderPath());
                    fixedCount++;
                }
            }
            lastPath = checks.get(checks.size() - 1).folderPath();
            checks = fileCountPort.compareFileCounts(lastPath, BATCH_SIZE);
        }
        log.info("폴더의 파일 수 확인 끝: {}개 고침", fixedCount);
        return fixedCount;
    }
}
