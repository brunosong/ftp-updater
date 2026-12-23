package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.record.FileRecordResponse;
import com.ftpupdater.api.upload.application.port.in.BrowseFilesUseCase;
import com.ftpupdater.api.upload.application.port.in.DeleteFileUseCase;
import com.ftpupdater.api.upload.application.port.in.DownloadFileUseCase;
import com.ftpupdater.api.upload.application.port.in.FolderSummary;
import com.ftpupdater.api.upload.application.port.in.MoveResult;
import com.ftpupdater.api.upload.application.port.in.MoveUseCase;
import com.ftpupdater.api.upload.application.port.in.Requester;
import com.ftpupdater.api.upload.application.port.in.UploadFileUseCase;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.upload.domain.StoredFile;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * [입력 어댑터] 폴더·파일 목록, 올리기, 내려받기, 삭제 HTTP API. 모두 로그인(토큰)이 필요합니다.
 *
 *   GET    /api/folders?parentPath=/images                     하위 폴더 목록 (맨 위는 parentPath=/)
 *   GET    /api/files?folderPath=/images&afterName=&size=200   파일 목록 (이름순, 나눠서)
 *
 *   PUT    /api/files?folderPath=&fileName=          올리기. 요청 본문(body)이 파일 그 자체 (application/octet-stream)
 *   GET    /api/files/content?folderPath=&fileName=  내려받기. 응답 본문(body)이 파일 그 자체
 *   DELETE /api/files?folderPath=&fileName=          지우기
 *   POST   /api/files/move                           옮기기. 본문 JSON (MoveRequest 참고)
 *
 * 목록은 서버 DB에서 읽습니다. 올리기·내려받기·삭제는 모두 이 서버를 거쳐 저장소(SFTP)와 주고받고,
 * 끝나면 서버가 기록을 남깁니다. (올리기와 삭제는 남긴 기록을 응답으로 돌려줌, 옮기기는 파일마다 한 줄)
 *
 * "누가"는 토큰(jwt)에서, "어디서"는 접속 IP에서 꺼냅니다. 클라이언트가 보낸 값을 믿지 않습니다.
 * 폴더 경로와 파일 이름은 FilePathRules 로 검사합니다. ("/../" 같은 경로 거부)
 */
@RestController
class FileController {

    private final BrowseFilesUseCase browseFilesUseCase;
    private final UploadFileUseCase uploadFileUseCase;
    private final DownloadFileUseCase downloadFileUseCase;
    private final DeleteFileUseCase deleteFileUseCase;
    private final MoveUseCase moveUseCase;

    FileController(BrowseFilesUseCase browseFilesUseCase, UploadFileUseCase uploadFileUseCase,
                   DownloadFileUseCase downloadFileUseCase, DeleteFileUseCase deleteFileUseCase,
                   MoveUseCase moveUseCase) {
        this.browseFilesUseCase = browseFilesUseCase;
        this.uploadFileUseCase = uploadFileUseCase;
        this.downloadFileUseCase = downloadFileUseCase;
        this.deleteFileUseCase = deleteFileUseCase;
        this.moveUseCase = moveUseCase;
    }

    // ═════════════════════════ 목록 ═════════════════════════

    @GetMapping("/api/folders")
    List<FolderSummary> listFolders(@RequestParam(defaultValue = "/") String parentPath) {
        return browseFilesUseCase.listChildFolders(parentPath);
    }

    @GetMapping("/api/files")
    List<StoredFileResponse> listFiles(@RequestParam String folderPath,
                                       @RequestParam(required = false) String afterName,
                                       @RequestParam(defaultValue = "200") int size) {
        List<StoredFileResponse> responses = new ArrayList<>();
        for (StoredFile file : browseFilesUseCase.listFiles(folderPath, afterName, size)) {
            responses.add(StoredFileResponse.from(file));
        }
        return responses;
    }

    // ═════════════════════════ 올리기 ═════════════════════════

    /**
     * 파일을 받아 저장소에 저장합니다. 파일을 메모리에 다 올리지 않고, 받는 대로 저장소로 흘려보냅니다.
     * 같은 이름 파일이 있으면 덮어씁니다. 성공하면 남긴 기록(action: NEW 또는 OVERWRITE)을 돌려줍니다.
     */
    @PutMapping(value = "/api/files", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    FileRecordResponse upload(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam @Pattern(regexp = FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
            String folderPath,
            @RequestParam @Pattern(regexp = FilePathRules.FILE_NAME, message = FilePathRules.FILE_NAME_MESSAGE)
            String fileName,
            @RequestHeader(value = ClientVersionHeader.NAME, required = false) String clientVersion,
            HttpServletRequest httpRequest,
            InputStream content) {
        Requester requester = toRequester(jwt, clientVersion, httpRequest);
        FileRecord record = uploadFileUseCase.upload(requester, folderPath, fileName, content);
        return FileRecordResponse.from(record);
    }

    // ═════════════════════════ 내려받기 ═════════════════════════

    /**
     * 파일 내용을 보냅니다. 저장소에서 읽는 대로 흘려보내서 큰 파일도 메모리에 다 올리지 않습니다.
     *
     * 보내기 전에 목록에 있는 파일인지 먼저 확인합니다.
     * (없으면 404 JSON 오류. 파일을 보내기 시작한 뒤에는 오류 JSON 을 보낼 수 없어서)
     */
    @GetMapping("/api/files/content")
    void download(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam @Pattern(regexp = FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
            String folderPath,
            @RequestParam @Pattern(regexp = FilePathRules.FILE_NAME, message = FilePathRules.FILE_NAME_MESSAGE)
            String fileName,
            @RequestHeader(value = ClientVersionHeader.NAME, required = false) String clientVersion,
            HttpServletRequest httpRequest,
            HttpServletResponse response) throws IOException {
        downloadFileUseCase.findFile(folderPath, fileName); // 없으면 여기서 404

        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        Requester requester = toRequester(jwt, clientVersion, httpRequest);
        downloadFileUseCase.download(requester, folderPath, fileName, response.getOutputStream());
    }

    // ═════════════════════════ 삭제 ═════════════════════════

    /** 파일을 지웁니다. 성공하면 남긴 기록(action: DELETE)을 돌려줍니다. */
    @DeleteMapping("/api/files")
    FileRecordResponse delete(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam @Pattern(regexp = FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
            String folderPath,
            @RequestParam @Pattern(regexp = FilePathRules.FILE_NAME, message = FilePathRules.FILE_NAME_MESSAGE)
            String fileName,
            @RequestHeader(value = ClientVersionHeader.NAME, required = false) String clientVersion,
            HttpServletRequest httpRequest) {
        Requester requester = toRequester(jwt, clientVersion, httpRequest);
        FileRecord record = deleteFileUseCase.delete(requester, folderPath, fileName);
        return FileRecordResponse.from(record);
    }

    // ═════════════════════════ 옮기기 ═════════════════════════

    /**
     * 파일이나 폴더를 다른 폴더로 옮깁니다. fileName 이 있으면 그 파일 하나, 없으면 folderPath 폴더를 통째로.
     * 옮긴 파일마다 기록(action: MOVE)을 남기고, 작업 번호와 옮긴 파일 수를 돌려줍니다.
     */
    @PostMapping(value = "/api/files/move", consumes = MediaType.APPLICATION_JSON_VALUE)
    MoveResponse move(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody @Valid MoveRequest request,
            @RequestHeader(value = ClientVersionHeader.NAME, required = false) String clientVersion,
            HttpServletRequest httpRequest) {
        Requester requester = toRequester(jwt, clientVersion, httpRequest);

        MoveResult result;
        if (request.fileName() == null) {
            result = moveUseCase.moveFolder(requester, request.folderPath(), request.targetFolderPath());
        } else {
            result = moveUseCase.moveFile(requester, request.folderPath(), request.fileName(), request.targetFolderPath());
        }
        return new MoveResponse(result.moveId(), result.newPath(), result.fileCount());
    }

    // ═════════════════════════ 도우미 ═════════════════════════

    /** 요청한 사람: "누가"는 토큰에서, "어디서"는 접속 IP에서 꺼냅니다. */
    private static Requester toRequester(Jwt jwt, String clientVersion, HttpServletRequest httpRequest) {
        return new Requester(
                jwt.getSubject(),               // 누가: 토큰의 아이디
                jwt.getClaimAsString("name"),   // 누가: 토큰의 이름
                httpRequest.getRemoteAddr(),    // 어디서: 접속 IP
                ClientVersionHeader.shorten(clientVersion));
    }
}
