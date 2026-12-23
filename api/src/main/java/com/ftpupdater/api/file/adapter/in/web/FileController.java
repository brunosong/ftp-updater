package com.ftpupdater.api.file.adapter.in.web;

import com.ftpupdater.api.common.request.ClientVersionHeader;
import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.common.request.RequesterReader;
import com.ftpupdater.api.file.FilePathRules;
import com.ftpupdater.api.file.StoredFile;
import com.ftpupdater.api.file.application.port.in.BrowseFilesUseCase;
import com.ftpupdater.api.file.application.port.in.DeleteFileUseCase;
import com.ftpupdater.api.file.application.port.in.FolderSummary;
import com.ftpupdater.api.file.application.port.in.MoveResult;
import com.ftpupdater.api.file.application.port.in.MoveUseCase;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.FileRecordResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * [입력 어댑터] 폴더·파일 목록, 삭제, 옮기기 HTTP API. 모두 로그인(토큰)이 필요합니다.
 *
 *   GET    /api/folders?parentPath=/images&afterName=&size=200 하위 폴더 목록 (이름순, 나눠서. 맨 위는 parentPath=/)
 *   GET    /api/files?folderPath=/images&afterName=&size=200   파일 목록 (이름순, 나눠서)
 *
 *   DELETE /api/files?folderPath=&fileName=          지우기
 *   POST   /api/files/move                           옮기기. 본문 JSON (MoveRequest 참고)
 *
 * 목록은 서버 DB에서 읽습니다. 삭제와 옮기기는 끝나면 서버가 기록을 남깁니다.
 * (삭제는 남긴 기록을 응답으로 돌려줌, 옮기기는 파일마다 한 줄)
 * 올리기(PUT /api/files)는 upload, 내려받기(GET /api/files/content)는 download 모듈에 있습니다.
 *
 * "누가"는 토큰(jwt)에서, "어디서"는 접속 IP에서 꺼냅니다. 클라이언트가 보낸 값을 믿지 않습니다.
 * 폴더 경로와 파일 이름은 FilePathRules 로 검사합니다. ("/../" 같은 경로 거부)
 */
@RestController
class FileController {

    private final BrowseFilesUseCase browseFilesUseCase;
    private final DeleteFileUseCase deleteFileUseCase;
    private final MoveUseCase moveUseCase;

    FileController(BrowseFilesUseCase browseFilesUseCase, DeleteFileUseCase deleteFileUseCase,
                   MoveUseCase moveUseCase) {
        this.browseFilesUseCase = browseFilesUseCase;
        this.deleteFileUseCase = deleteFileUseCase;
        this.moveUseCase = moveUseCase;
    }

    // ═════════════════════════ 목록 ═════════════════════════

    @GetMapping("/api/folders")
    List<FolderSummary> listFolders(@AuthenticationPrincipal Jwt jwt,
                                    @RequestParam(defaultValue = "/") String parentPath,
                                    @RequestParam(required = false) String afterName,
                                    @RequestParam(defaultValue = "200") int size) {
        return browseFilesUseCase.listChildFolders(jwt.getSubject(), parentPath, afterName, size);
    }

    @GetMapping("/api/files")
    List<StoredFileResponse> listFiles(@AuthenticationPrincipal Jwt jwt,
                                       @RequestParam String folderPath,
                                       @RequestParam(required = false) String afterName,
                                       @RequestParam(defaultValue = "200") int size) {
        List<StoredFileResponse> responses = new ArrayList<>();
        for (StoredFile file : browseFilesUseCase.listFiles(jwt.getSubject(), folderPath, afterName, size)) {
            responses.add(StoredFileResponse.from(file));
        }
        return responses;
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
        Requester requester = RequesterReader.read(jwt, clientVersion, httpRequest);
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
        Requester requester = RequesterReader.read(jwt, clientVersion, httpRequest);

        MoveResult result;
        if (request.fileName() == null) {
            result = moveUseCase.moveFolder(requester, request.folderPath(), request.targetFolderPath());
        } else {
            result = moveUseCase.moveFile(requester, request.folderPath(), request.fileName(), request.targetFolderPath());
        }
        return new MoveResponse(result.moveId(), result.newPath(), result.fileCount());
    }
}
