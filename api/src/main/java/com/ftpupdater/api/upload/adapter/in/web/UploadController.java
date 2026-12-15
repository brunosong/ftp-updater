package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.application.port.in.CompleteUploadUseCase;
import com.ftpupdater.api.upload.application.port.in.FailUploadUseCase;
import com.ftpupdater.api.upload.application.port.in.SearchUploadRecordsUseCase;
import com.ftpupdater.api.upload.application.port.in.StartUploadCommand;
import com.ftpupdater.api.upload.application.port.in.StartUploadUseCase;
import com.ftpupdater.api.upload.application.port.in.StartedUpload;
import com.ftpupdater.api.upload.application.port.in.UploadContentUseCase;
import com.ftpupdater.api.upload.application.port.in.UploadSearchCondition;
import com.ftpupdater.api.upload.domain.UploadRecord;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * [입력 어댑터] 업로드 기록 API.
 *
 *   POST /api/uploads                ① 업로드 시작 → 기록 생성 (상태: 업로드 중) + 파일을 보낼 곳(uploadTarget)
 *   ② 파일 보내기 (저장소 종류에 따라 uploadTarget 이 알려줌)
 *     - S3  : uploadTarget.url(임시 업로드 주소)로 저장소에 직접 PUT
 *             → POST /api/uploads/{id}/complete  서버가 저장소에서 확인 후 기록 완료
 *     - SFTP: PUT /api/uploads/{id}/content      서버가 받아서 저장, 해시 확인 후 기록 완료
 *   POST /api/uploads/{id}/fail         (클라이언트가 파일을 못 보낼 때) 실패로 기록
 *   GET  /api/uploads                   기록 검색 (최근 것부터)
 *
 * "완료"는 클라이언트 말만 믿지 않고, 서버가 저장소의 파일을 확인한 뒤에만 됩니다.
 *
 * "누가"는 토큰(jwt)에서, "어디서"는 접속 IP에서 꺼냅니다. 클라이언트가 보낸 값을 믿지 않습니다.
 */
@RestController
@RequestMapping("/api/uploads")
class UploadController {

    /** 검색 화면의 날짜(예: 2026-12-15)를 한국 시간 기준으로 해석합니다. */
    private static final ZoneId KOREA_TIME = ZoneId.of("Asia/Seoul");

    /** 클라이언트 프로그램 버전을 알려주는 HTTP 헤더 이름 */
    private static final String CLIENT_VERSION_HEADER = "X-Client-Version";
    private static final int MAX_CLIENT_VERSION_LENGTH = 50;

    private final StartUploadUseCase startUploadUseCase;
    private final UploadContentUseCase uploadContentUseCase;
    private final CompleteUploadUseCase completeUploadUseCase;
    private final FailUploadUseCase failUploadUseCase;
    private final SearchUploadRecordsUseCase searchUseCase;

    UploadController(StartUploadUseCase startUploadUseCase,
                     UploadContentUseCase uploadContentUseCase,
                     CompleteUploadUseCase completeUploadUseCase,
                     FailUploadUseCase failUploadUseCase,
                     SearchUploadRecordsUseCase searchUseCase) {
        this.startUploadUseCase = startUploadUseCase;
        this.uploadContentUseCase = uploadContentUseCase;
        this.completeUploadUseCase = completeUploadUseCase;
        this.failUploadUseCase = failUploadUseCase;
        this.searchUseCase = searchUseCase;
    }

    /** 업로드 시작: 기록을 만들고, 기록 번호(id)를 돌려줍니다. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    UploadRecordResponse start(@AuthenticationPrincipal Jwt jwt,
                               @Valid @RequestBody StartUploadRequest request,
                               @RequestHeader(value = CLIENT_VERSION_HEADER, required = false) String clientVersion,
                               HttpServletRequest httpRequest) {
        StartUploadCommand command = new StartUploadCommand(
                jwt.getSubject(),               // 누가: 토큰의 아이디
                jwt.getClaimAsString("name"),   // 누가: 토큰의 이름
                request.fileName(),
                request.fileSize(),
                request.fileHash(),
                request.folderPath(),
                httpRequest.getRemoteAddr(),    // 어디서: 접속 IP
                shortenClientVersion(clientVersion));

        StartedUpload started = startUploadUseCase.start(command);
        return UploadRecordResponse.started(started.record(), started.target());
    }

    /**
     * (S3) 임시 업로드 주소로 저장소에 직접 올린 뒤 "다 올렸어요".
     * 서버가 저장소에서 파일(크기, 해시)을 확인한 뒤에만 완료로 기록합니다.
     */
    @PostMapping("/{id}/complete")
    UploadRecordResponse complete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        UploadRecord record = completeUploadUseCase.complete(id, jwt.getSubject());
        return UploadRecordResponse.from(record);
    }

    /**
     * (SFTP) 파일 내용을 받아 SFTP에 저장합니다. 요청 본문(body)이 파일 그 자체입니다. (Content-Type: application/octet-stream)
     * 파일을 메모리에 다 올리지 않고, 받는 대로 SFTP로 흘려보냅니다. (큰 파일도 괜찮음)
     */
    @PutMapping(value = "/{id}/content", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    UploadRecordResponse uploadContent(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                                       InputStream content) {
        UploadRecord record = uploadContentUseCase.uploadContent(id, jwt.getSubject(), content);
        return UploadRecordResponse.from(record);
    }

    /** 클라이언트 쪽 문제로 파일을 못 보낼 때 실패로 기록합니다. 본인이 시작한 기록만 가능합니다. */
    @PostMapping("/{id}/fail")
    UploadRecordResponse fail(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                              @Valid @RequestBody FailUploadRequest request) {
        UploadRecord record = failUploadUseCase.fail(id, jwt.getSubject(), request.reason());
        return UploadRecordResponse.from(record);
    }

    /**
     * 기록 검색. 모든 조건은 생략할 수 있습니다.
     * 예: GET /api/uploads?username=hong&folderPath=/images&from=2026-12-01&to=2026-12-15
     *
     * 다음 페이지: 지난 결과의 마지막 id 를 beforeId 로 넘깁니다.
     */
    @GetMapping
    List<UploadRecordResponse> search(@RequestParam(required = false) String username,
                                      @RequestParam(required = false) String folderPath,
                                      @RequestParam(required = false) String fileName,
                                      @RequestParam(required = false) LocalDate from,
                                      @RequestParam(required = false) LocalDate to,
                                      @RequestParam(required = false) Long beforeId,
                                      @RequestParam(defaultValue = "50") int size) {
        UploadSearchCondition condition = new UploadSearchCondition(
                emptyToNull(username),
                emptyToNull(folderPath),
                emptyToNull(fileName),
                startOfDay(from),
                startOfNextDay(to),
                beforeId,
                size);

        List<UploadRecordResponse> responses = new ArrayList<>();
        for (UploadRecord record : searchUseCase.search(condition)) {
            responses.add(UploadRecordResponse.from(record));
        }
        return responses;
    }

    // ───────── 아래는 HTTP 값 → 유스케이스 값 변환 도우미 ─────────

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

    private static String shortenClientVersion(String clientVersion) {
        if (clientVersion == null || clientVersion.isBlank()) {
            return null;
        }
        if (clientVersion.length() > MAX_CLIENT_VERSION_LENGTH) {
            return clientVersion.substring(0, MAX_CLIENT_VERSION_LENGTH);
        }
        return clientVersion;
    }
}
