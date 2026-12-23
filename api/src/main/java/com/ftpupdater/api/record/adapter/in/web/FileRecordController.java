package com.ftpupdater.api.record.adapter.in.web;

import com.ftpupdater.api.record.application.port.in.FileHistoryCondition;
import com.ftpupdater.api.record.application.port.in.FileRecordPosition;
import com.ftpupdater.api.record.application.port.in.FileRecordSearchCondition;
import com.ftpupdater.api.record.application.port.in.InvalidRecordSearchException;
import com.ftpupdater.api.record.application.port.in.SearchFileRecordsUseCase;
import com.ftpupdater.api.record.FileAction;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.FileRecordResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * [입력 어댑터] 기록 검색 HTTP API. 로그인(토큰)이 필요합니다.
 *
 *   GET /api/records?folderPath=/images&fileName=banner&from=2026-11-30T15:00:00Z&to=2026-12-15T15:00:00Z
 *       데스크톱 프로그램의 기록 창이 씁니다. **로그인한 사람 자신의 기록만** 돌려줍니다.
 *       "누구의 기록인가"는 요청으로 받지 않고 토큰에서 꺼냅니다. (다른 사람 아이디를 보내도 무시)
 *
 *   GET /api/admin/records?...&username=hong&action=DOWNLOAD
 *       관리자 페이지가 씁니다. 관리자만 부를 수 있습니다. (SecurityConfig 가 /api/admin/** 을 막음)
 *       모든 사람의 기록을 봅니다. 위 조건에 더해 사람(username)과 작업 종류(action: NEW, OVERWRITE, DOWNLOAD, DELETE, MOVE)로도 거를 수 있습니다.
 *
 * 기간(from 이상, to 미만)은 UTC 시각(ISO-8601)으로 받습니다. 서버는 시간대를 가정하지 않습니다.
 *   "한국 날짜 2026-12-01 하루" 는 화면(사용자 쪽)이 자기 시간대로 바꿔서 보냅니다:
 *   from=2026-11-30T15:00:00Z & to=2026-12-01T15:00:00Z
 *
 * 기간은 꼭 있어야 하고 최대 한 달(31일)입니다. 없거나 길면 400. 다른 조건은 생략할 수 있습니다.
 *
 *   GET /api/records/file?folderPath=/images&fileName=banner.png        이 파일에 내가 한 일
 *   GET /api/admin/records/file?folderPath=/images&fileName=banner.png  이 파일에 모두가 한 일 (관리자만)
 *       파일 하나의 이력. 기간 없이 처음부터 끝까지 봅니다. 폴더와 이름은 정확히 일치해야 합니다.
 *
 * 모두 최근 것부터 돌려줍니다.
 * 다음 페이지: 지난 결과 마지막 기록의 recordedAt 을 beforeTime 으로, id 를 beforeId 로 함께 넘깁니다.
 */
@RestController
class FileRecordController {

    private final SearchFileRecordsUseCase searchUseCase;

    FileRecordController(SearchFileRecordsUseCase searchUseCase) {
        this.searchUseCase = searchUseCase;
    }

    /** 내 기록 검색. 언제나 로그인한 사람 자신의 기록만 돌려줍니다. */
    @GetMapping("/api/records")
    List<FileRecordResponse> searchMine(@AuthenticationPrincipal Jwt jwt,
                                        @RequestParam(required = false) String folderPath,
                                        @RequestParam(required = false) String fileName,
                                        @RequestParam(required = false) Instant from,
                                        @RequestParam(required = false) Instant to,
                                        @RequestParam(required = false) Instant beforeTime,
                                        @RequestParam(required = false) Long beforeId,
                                        @RequestParam(defaultValue = "50") int size) {
        FileRecordSearchCondition condition = new FileRecordSearchCondition(
                jwt.getSubject(), // 누구의 기록: 토큰의 아이디 (null 이면 전체가 나오므로 요청 값을 쓰지 않음)
                emptyToNull(folderPath),
                emptyToNull(fileName),
                null, // 작업 종류: 전체
                from,
                to,
                positionOrNull(beforeTime, beforeId),
                size);
        return toResponses(searchUseCase.search(condition));
    }

    /** 관리자 페이지용 기록 검색. 작업 종류(action)로도 거를 수 있습니다. */
    @GetMapping("/api/admin/records")
    List<FileRecordResponse> searchForAdmin(@RequestParam(required = false) String username,
                                            @RequestParam(required = false) String folderPath,
                                            @RequestParam(required = false) String fileName,
                                            @RequestParam(required = false) FileAction action,
                                            @RequestParam(required = false) Instant from,
                                            @RequestParam(required = false) Instant to,
                                            @RequestParam(required = false) Instant beforeTime,
                                            @RequestParam(required = false) Long beforeId,
                                            @RequestParam(defaultValue = "50") int size) {
        FileRecordSearchCondition condition = new FileRecordSearchCondition(
                emptyToNull(username),
                emptyToNull(folderPath),
                emptyToNull(fileName),
                action,
                from,
                to,
                positionOrNull(beforeTime, beforeId),
                size);
        return toResponses(searchUseCase.search(condition));
    }

    /** 이 파일에 내가 한 일. 언제나 로그인한 사람 자신의 기록만 돌려줍니다. */
    @GetMapping("/api/records/file")
    List<FileRecordResponse> findMyFileHistory(@AuthenticationPrincipal Jwt jwt,
                                               @RequestParam String folderPath,
                                               @RequestParam String fileName,
                                               @RequestParam(required = false) Instant beforeTime,
                                               @RequestParam(required = false) Long beforeId,
                                               @RequestParam(defaultValue = "50") int size) {
        FileHistoryCondition condition = new FileHistoryCondition(
                jwt.getSubject(), // 누구의 기록: 토큰의 아이디 (null 이면 전체가 나오므로 요청 값을 쓰지 않음)
                folderPath, fileName, positionOrNull(beforeTime, beforeId), size);
        return toResponses(searchUseCase.findFileHistory(condition));
    }

    /** 이 파일에 모두가 한 일. 관리자만 */
    @GetMapping("/api/admin/records/file")
    List<FileRecordResponse> findFileHistoryForAdmin(@RequestParam String folderPath,
                                                     @RequestParam String fileName,
                                                     @RequestParam(required = false) Instant beforeTime,
                                                     @RequestParam(required = false) Long beforeId,
                                                     @RequestParam(defaultValue = "50") int size) {
        FileHistoryCondition condition = new FileHistoryCondition(
                null, // 모든 사람
                folderPath, fileName, positionOrNull(beforeTime, beforeId), size);
        return toResponses(searchUseCase.findFileHistory(condition));
    }

    private static List<FileRecordResponse> toResponses(List<FileRecord> records) {
        List<FileRecordResponse> responses = new ArrayList<>();
        for (FileRecord record : records) {
            responses.add(FileRecordResponse.from(record));
        }
        return responses;
    }

    /** 다음 페이지 위치. 둘 다 없으면 첫 페이지입니다. 하나만 오면 같은 페이지를 계속 돌려주게 되므로 거절합니다. */
    private static FileRecordPosition positionOrNull(Instant beforeTime, Long beforeId) {
        if (beforeTime == null && beforeId == null) {
            return null;
        }
        if (beforeTime == null || beforeId == null) {
            throw new InvalidRecordSearchException("다음 페이지는 beforeTime 과 beforeId 를 함께 보내야 합니다.");
        }
        return new FileRecordPosition(beforeTime, beforeId);
    }

    /** 빈 글자("")는 "조건 없음"(null)으로 봅니다. */
    private static String emptyToNull(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return text.trim();
    }
}
