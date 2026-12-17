package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.application.port.in.FileRecordSearchCondition;
import com.ftpupdater.api.upload.application.port.in.SearchFileRecordsUseCase;
import com.ftpupdater.api.upload.domain.FileRecord;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * [입력 어댑터] 기록 검색 HTTP API. 로그인(토큰)이 필요합니다.
 *
 *   GET /api/records?username=hong&folderPath=/images&fileName=banner&from=2026-12-01&to=2026-12-15
 *
 * 모든 조건은 생략할 수 있습니다. 최근 것부터 돌려줍니다.
 * 다음 페이지: 지난 결과의 마지막 id 를 beforeId 로 넘깁니다.
 */
@RestController
class FileRecordController {

    /** 검색 화면의 날짜(예: 2026-12-15)를 한국 시간 기준으로 해석합니다. */
    private static final ZoneId KOREA_TIME = ZoneId.of("Asia/Seoul");

    private final SearchFileRecordsUseCase searchUseCase;

    FileRecordController(SearchFileRecordsUseCase searchUseCase) {
        this.searchUseCase = searchUseCase;
    }

    @GetMapping("/api/records")
    List<FileRecordResponse> search(@RequestParam(required = false) String username,
                                    @RequestParam(required = false) String folderPath,
                                    @RequestParam(required = false) String fileName,
                                    @RequestParam(required = false) LocalDate from,
                                    @RequestParam(required = false) LocalDate to,
                                    @RequestParam(required = false) Long beforeId,
                                    @RequestParam(defaultValue = "50") int size) {
        FileRecordSearchCondition condition = new FileRecordSearchCondition(
                emptyToNull(username),
                emptyToNull(folderPath),
                emptyToNull(fileName),
                startOfDay(from),
                startOfNextDay(to),
                beforeId,
                size);

        List<FileRecordResponse> responses = new ArrayList<>();
        for (FileRecord record : searchUseCase.search(condition)) {
            responses.add(FileRecordResponse.from(record));
        }
        return responses;
    }

    /** 빈 글자("")는 "조건 없음"(null)으로 봅니다. */
    private static String emptyToNull(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return text.trim();
    }

    /** 시작 날짜 → 그날 0시 (한국 시간) */
    private static Instant startOfDay(LocalDate date) {
        if (date == null) {
            return null;
        }
        return date.atStartOfDay(KOREA_TIME).toInstant();
    }

    /** 끝 날짜 → 다음날 0시 (한국 시간). 끝 날짜 당일도 검색에 포함되게 합니다. */
    private static Instant startOfNextDay(LocalDate date) {
        if (date == null) {
            return null;
        }
        return date.plusDays(1).atStartOfDay(KOREA_TIME).toInstant();
    }
}
