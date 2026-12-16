package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.application.port.in.BrowseFilesUseCase;
import com.ftpupdater.api.upload.application.port.in.DeleteFileCommand;
import com.ftpupdater.api.upload.application.port.in.DeleteFileUseCase;
import com.ftpupdater.api.upload.application.port.in.DownloadFileUseCase;
import com.ftpupdater.api.upload.application.port.in.FolderSummary;
import com.ftpupdater.api.upload.application.port.in.PreparedDownload;
import com.ftpupdater.api.upload.application.port.in.SyncResult;
import com.ftpupdater.api.upload.application.port.in.SyncStorageUseCase;
import com.ftpupdater.api.upload.domain.StoredFile;
import com.ftpupdater.api.upload.domain.UploadRecord;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * [입력 어댑터] 폴더·파일 목록, 내려받기, 삭제 HTTP API. 모두 로그인(토큰)이 필요합니다.
 *
 *   GET    /api/folders?parentPath=/images             하위 폴더 목록 (맨 위는 parentPath=/)
 *   GET    /api/files?folderPath=/images&afterName=&size=200   파일 목록 (이름순, 나눠서)
 *   POST   /api/files/sync                             저장소와 목록 맞추기
 *
 *   GET    /api/files/download?folderPath=&fileName=   ① 내려받기 준비: 파일 크기와 받을 주소
 *     - S3  : 받을 주소 = 저장소의 임시 내려받기 주소 (직접 받음)
 *     - SFTP: 받을 주소 = GET /api/files/content?...  (이 서버가 저장소에서 읽어서 보냄)
 *   GET    /api/files/content?folderPath=&fileName=    ② (SFTP) 파일 내용
 *
 *   DELETE /api/files?folderPath=&fileName=            파일 지우기 → 삭제 기록을 돌려줌
 *
 * 목록은 서버 DB에서 읽습니다. 저장소에 직접 가지 않아서 빠르고 저장소에 부담이 없습니다.
 * 내려받기와 삭제는 실제 저장소에서 파일이 있는지 확인합니다.
 *
 * 폴더 경로와 파일 이름은 업로드와 같은 규칙(FilePathRules)으로 검사합니다. ("/../" 같은 경로 거부)
 */
@RestController
class FileController {

    private final BrowseFilesUseCase browseFilesUseCase;
    private final SyncStorageUseCase syncStorageUseCase;
    private final DownloadFileUseCase downloadFileUseCase;
    private final DeleteFileUseCase deleteFileUseCase;

    FileController(BrowseFilesUseCase browseFilesUseCase, SyncStorageUseCase syncStorageUseCase,
                   DownloadFileUseCase downloadFileUseCase, DeleteFileUseCase deleteFileUseCase) {
        this.browseFilesUseCase = browseFilesUseCase;
        this.syncStorageUseCase = syncStorageUseCase;
        this.downloadFileUseCase = downloadFileUseCase;
        this.deleteFileUseCase = deleteFileUseCase;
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

    /** 저장소 전체를 훑으므로 오래 걸릴 수 있습니다. 끝나면 결과(개수)를 돌려줍니다. */
    @PostMapping("/api/files/sync")
    SyncResult sync(@AuthenticationPrincipal Jwt jwt) {
        return syncStorageUseCase.syncWithStorage(jwt.getSubject());
    }

    // ═════════════════════════ 내려받기 ═════════════════════════

    /** ① 내려받기 준비: 파일이 있는지 확인하고, 크기와 받을 주소를 알려줍니다. */
    @GetMapping("/api/files/download")
    DownloadResponse prepareDownload(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam @Pattern(regexp = FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
            String folderPath,
            @RequestParam @Pattern(regexp = FilePathRules.FILE_NAME, message = FilePathRules.FILE_NAME_MESSAGE)
            String fileName) {
        PreparedDownload prepared = downloadFileUseCase.prepareDownload(jwt.getSubject(), folderPath, fileName);

        if (prepared.target().direct()) {
            return new DownloadResponse(folderPath, fileName, prepared.fileSize(), true, prepared.target().url());
        }
        String serverUrl = "/api/files/content?folderPath=" + encode(folderPath) + "&fileName=" + encode(fileName);
        return new DownloadResponse(folderPath, fileName, prepared.fileSize(), false, serverUrl);
    }

    /**
     * ② (SFTP) 파일 내용을 보냅니다. 응답 본문(body)이 파일 그 자체입니다.
     * 저장소에서 읽는 대로 흘려보내서 큰 파일도 메모리에 다 올리지 않습니다.
     *
     * 보내기 전에 파일이 있는지 확인합니다. (없으면 404 JSON 오류. 파일을 보내기 시작한 뒤에는 오류 JSON 을 보낼 수 없어서)
     */
    @GetMapping("/api/files/content")
    void downloadContent(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam @Pattern(regexp = FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
            String folderPath,
            @RequestParam @Pattern(regexp = FilePathRules.FILE_NAME, message = FilePathRules.FILE_NAME_MESSAGE)
            String fileName,
            HttpServletResponse response) throws IOException {
        long fileSize = downloadFileUseCase.findFileSize(folderPath, fileName);

        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setContentLengthLong(fileSize);
        downloadFileUseCase.writeContent(jwt.getSubject(), folderPath, fileName, response.getOutputStream());
    }

    /** 주소 뒤에 붙이는 값(?folderPath=...)에 쓸 수 있게 바꿉니다. 공백은 %20 으로. */
    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    // ═════════════════════════ 삭제 ═════════════════════════

    /**
     * 파일 지우기. "누가"는 토큰에서, "어디서"는 접속 IP에서 꺼냅니다.
     * 성공하면 삭제 기록(action: DELETE, status: COMPLETED)을 돌려줍니다.
     */
    @DeleteMapping("/api/files")
    UploadRecordResponse delete(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam @Pattern(regexp = FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
            String folderPath,
            @RequestParam @Pattern(regexp = FilePathRules.FILE_NAME, message = FilePathRules.FILE_NAME_MESSAGE)
            String fileName,
            @RequestHeader(value = ClientVersionHeader.NAME, required = false) String clientVersion,
            HttpServletRequest httpRequest) {
        DeleteFileCommand command = new DeleteFileCommand(
                jwt.getSubject(),               // 누가: 토큰의 아이디
                jwt.getClaimAsString("name"),   // 누가: 토큰의 이름
                folderPath,
                fileName,
                httpRequest.getRemoteAddr(),    // 어디서: 접속 IP
                ClientVersionHeader.shorten(clientVersion));

        UploadRecord record = deleteFileUseCase.delete(command);
        return UploadRecordResponse.from(record);
    }
}
