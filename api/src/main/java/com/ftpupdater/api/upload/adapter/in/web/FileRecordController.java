package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.application.port.in.FileRecordSearchCondition;
import com.ftpupdater.api.upload.application.port.in.SearchFileRecordsUseCase;
import com.ftpupdater.api.upload.domain.FileAction;
import com.ftpupdater.api.upload.domain.FileRecord;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * [입력 어댑터] 기록 검색 HTTP API. 로그인(토큰)이 필요합니다.
 *
 *   GET /api/records?username=hong&folderPath=/images&fileName=banner&from=2026-11-30T15:00:00Z&to=2026-12-15T15:00:00Z
 *       데스크톱 프로그램의 기록 창이 씁니다. (로그인한 사람 누구나)
 *
 *   GET /api/admin/records?...&action=DOWNLOAD
 *       관리자 페이지가 씁니다. 관리자만 부를 수 있습니다. (SecurityConfig 가 /api/admin/** 을 막음)
 *       조건은 위와 같고, 작업 종류(action: NEW, OVERWRITE, DOWNLOAD, DELETE, MOVE)로도 거를 수 있습니다.
 *
 * 기간(from 이상, to 미만)은 UTC 시각(ISO-8601)으로 받습니다. 서버는 시간대를 가정하지 않습니다.
 *   "한국 날짜 2026-12-01 하루" 는 화면(사용자 쪽)이 자기 시간대로 바꿔서 보냅니다:
 *   from=2026-11-30T15:00:00Z & to=2026-12-01T15:00:00Z
 *
 * 모든 조건은 생략할 수 있습니다. 최근 것부터 돌려줍니다.
 * 다음 페이지: 지난 결과의 마지막 id 를 beforeId 로 넘깁니다.
 */
@RestController
class FileRecordController {

    private final SearchFileRecordsUseCase searchUseCase;

    FileRecordController(SearchFileRecordsUseCase searchUseCase) {
        this.searchUseCase = searchUseCase;
    }

    @GetMapping("/api/records")
    List<FileRecordResponse> search(@RequestParam(required = false) String username,
                                    @RequestParam(required = false) String folderPath,
                                    @RequestParam(required = false) String fileName,
                                    @RequestParam(required = false) Instant from,
                                    @RequestParam(required = false) Instant to,
                                    @RequestParam(required = false) Long beforeId,
                                    @RequestParam(defaultValue = "50") int size) {
        FileRecordSearchCondition condition = new FileRecordSearchCondition(
                emptyToNull(username),
                emptyToNull(folderPath),
                emptyToNull(fileName),
                null, // 작업 종류: 전체
                from,
                to,
                beforeId,
                size);
        return searchRecords(condition);
    }

    /** 관리자 페이지용 기록 검색. 작업 종류(action)로도 거를 수 있습니다. */
    @GetMapping("/api/admin/records")
    List<FileRecordResponse> searchForAdmin(@RequestParam(required = false) String username,
                                            @RequestParam(required = false) String folderPath,
                                            @RequestParam(required = false) String fileName,
                                            @RequestParam(required = false) FileAction action,
                                            @RequestParam(required = false) Instant from,
                                            @RequestParam(required = false) Instant to,
                                            @RequestParam(required = false) Long beforeId,
                                            @RequestParam(defaultValue = "50") int size) {
        FileRecordSearchCondition condition = new FileRecordSearchCondition(
                emptyToNull(username),
                emptyToNull(folderPath),
                emptyToNull(fileName),
                action,
                from,
                to,
                beforeId,
                size);
        return searchRecords(condition);
    }

    private List<FileRecordResponse> searchRecords(FileRecordSearchCondition condition) {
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
}
