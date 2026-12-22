package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.FileHistoryCondition;
import com.ftpupdater.api.upload.application.port.in.FileRecordSearchCondition;
import com.ftpupdater.api.upload.application.port.in.InvalidRecordSearchException;
import com.ftpupdater.api.upload.application.port.in.SearchFileRecordsUseCase;
import com.ftpupdater.api.upload.application.port.out.LoadFileRecordPort;
import com.ftpupdater.api.upload.domain.FileRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * [유스케이스 구현] 기록 검색.
 *
 *   - 기록 검색      : 기간이 꼭 있어야 하고 최대 한 달. 기록 표가 달마다 나뉘어 있어서, 기간이 있으면 많아야 달 표 두세 개만 읽습니다.
 *   - 파일 하나의 이력: 기간 없이 전체. 파일 하나는 인덱스로 바로 찾아서 달이 많아도 괜찮습니다.
 */
@Service
class FileRecordService implements SearchFileRecordsUseCase {

    /** 검색 한 번에 돌려주는 최대 개수 (너무 많이 요청해서 서버가 느려지지 않게) */
    private static final int MAX_SEARCH_SIZE = 100;

    /**
     * 한 번에 검색할 수 있는 가장 긴 기간: 한 달 = 31일.
     * 한 시간을 더한 이유: 서머타임이 있는 나라에서는 날짜로 31일을 골라도 실제로는 31일 + 1시간일 수 있습니다.
     */
    private static final Duration MAX_PERIOD = Duration.ofDays(31).plusHours(1);

    private final LoadFileRecordPort loadPort;

    FileRecordService(LoadFileRecordPort loadPort) {
        this.loadPort = loadPort;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FileRecord> search(FileRecordSearchCondition condition) {
        checkPeriod(condition.from(), condition.to());

        FileRecordSearchCondition limited = new FileRecordSearchCondition(
                condition.username(), condition.folderPath(), condition.fileName(), condition.action(),
                condition.from(), condition.to(), condition.before(), limitSize(condition.size()));
        return loadPort.search(limited);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FileRecord> findFileHistory(FileHistoryCondition condition) {
        FileHistoryCondition limited = new FileHistoryCondition(
                condition.username(), condition.folderPath(), condition.fileName(),
                condition.before(), limitSize(condition.size()));
        return loadPort.findFileHistory(limited);
    }

    /** 화면에서도 막지만, 주소를 직접 부르는 요청도 있어서 서버가 꼭 확인합니다. */
    private static void checkPeriod(Instant from, Instant to) {
        if (from == null || to == null) {
            throw new InvalidRecordSearchException("검색 기간(시작과 끝)을 넣어 주세요.");
        }
        if (!from.isBefore(to)) {
            throw new InvalidRecordSearchException("시작이 끝보다 빨라야 합니다.");
        }
        if (Duration.between(from, to).compareTo(MAX_PERIOD) > 0) {
            throw new InvalidRecordSearchException("검색 기간은 최대 한 달(31일)입니다.");
        }
    }

    private static int limitSize(int size) {
        return Math.clamp(size, 1, MAX_SEARCH_SIZE);
    }
}
