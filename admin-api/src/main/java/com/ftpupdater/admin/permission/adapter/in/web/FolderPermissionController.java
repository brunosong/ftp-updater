package com.ftpupdater.admin.permission.adapter.in.web;

import com.ftpupdater.admin.common.request.OperatorReader;
import com.ftpupdater.admin.permission.application.port.in.BrowsePermissionUseCase;
import com.ftpupdater.admin.permission.application.port.in.ManageFolderPermissionUseCase;
import com.ftpupdater.admin.permission.domain.FolderPermission;
import com.ftpupdater.admin.permission.domain.PermissionFolder;
import com.ftpupdater.admin.permission.domain.PermissionGroup;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * [입력 어댑터] 폴더 권한 API. 관리자 토큰만 들어올 수 있습니다. (SecurityConfig 가 모든 주소를 막음)
 *
 *   GET  /api/admin/permissions?afterName=&size=             폴더 권한 목록
 *   GET  /api/admin/permissions/{id}                         폴더 권한 하나
 *   POST /api/admin/permissions                              만들기 {"name"}
 *   POST /api/admin/permissions/{id}/rename                  이름 바꾸기 {"name"}
 *   POST /api/admin/permissions/{id}/delete                  지우기 (가진 그룹이 없을 때만)
 *   POST /api/admin/permissions/{id}/upload-modes            올릴 때 쓸 수 있는 접속 {"allowNormal","allowTranscoding"}
 *   GET  /api/admin/permissions/{id}/groups?afterName=       이 권한을 가진 그룹
 *   GET  /api/admin/permissions/{id}/folders?afterPath=      권한에 든 폴더
 *   POST /api/admin/permissions/{id}/folders                 넣거나 바꾸기 {"folderPath","canUpload","canChange"}
 *   POST /api/admin/permissions/{id}/folders/remove          삭제 {"folderPath"}
 *   GET  /api/admin/permission-folders?parentPath=/&afterPath=  고를 수 있는 폴더 (파일 목록에 있는 폴더)
 */
@RestController
class FolderPermissionController {

    private static final String PERMISSIONS = "/api/admin/permissions";

    private final BrowsePermissionUseCase browse;
    private final ManageFolderPermissionUseCase manage;

    FolderPermissionController(BrowsePermissionUseCase browse, ManageFolderPermissionUseCase manage) {
        this.browse = browse;
        this.manage = manage;
    }

    // ───────── 권한 ─────────

    @GetMapping(PERMISSIONS)
    List<FolderPermission> listPermissions(@RequestParam(required = false) String afterName,
                                           @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listPermissions(afterName, size);
    }

    @GetMapping(PERMISSIONS + "/{permissionId}")
    FolderPermission getPermission(@PathVariable long permissionId) {
        return browse.getPermission(permissionId);
    }

    @PostMapping(PERMISSIONS)
    @ResponseStatus(HttpStatus.CREATED)
    FolderPermission createPermission(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest,
                                      @RequestBody @Valid PermissionRequests.Name request) {
        return manage.createPermission(OperatorReader.read(jwt, httpRequest), request.name().strip());
    }

    @PostMapping(PERMISSIONS + "/{permissionId}/rename")
    FolderPermission renamePermission(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest,
                                      @PathVariable long permissionId, @RequestBody @Valid PermissionRequests.Name request) {
        return manage.renamePermission(OperatorReader.read(jwt, httpRequest), permissionId, request.name().strip());
    }

    @PostMapping(PERMISSIONS + "/{permissionId}/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deletePermission(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long permissionId) {
        manage.deletePermission(OperatorReader.read(jwt, httpRequest), permissionId);
    }

    @PostMapping(PERMISSIONS + "/{permissionId}/upload-modes")
    FolderPermission changeUploadModes(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest,
                                       @PathVariable long permissionId,
                                       @RequestBody @Valid PermissionRequests.UploadModes request) {
        return manage.changeUploadModes(OperatorReader.read(jwt, httpRequest), permissionId,
                request.allowNormal(), request.allowTranscoding());
    }

    @GetMapping(PERMISSIONS + "/{permissionId}/groups")
    List<PermissionGroup> listGroups(@PathVariable long permissionId, @RequestParam(required = false) String afterName,
                                     @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listGroupsWith(permissionId, afterName, size);
    }

    // ───────── 권한에 든 폴더 ─────────

    @GetMapping(PERMISSIONS + "/{permissionId}/folders")
    List<PermissionFolder> listFolders(@PathVariable long permissionId, @RequestParam(required = false) String afterPath,
                                       @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listFolders(permissionId, afterPath, size);
    }

    @PostMapping(PERMISSIONS + "/{permissionId}/folders")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void allowFolder(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long permissionId,
                     @RequestBody @Valid PermissionRequests.Folder request) {
        manage.allowFolder(OperatorReader.read(jwt, httpRequest), permissionId,
                request.folderPath(), request.canUpload(), request.canChange());
    }

    @PostMapping(PERMISSIONS + "/{permissionId}/folders/remove")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void disallowFolder(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long permissionId,
                        @RequestBody @Valid PermissionRequests.FolderToRemove request) {
        manage.disallowFolder(OperatorReader.read(jwt, httpRequest), permissionId, request.folderPath());
    }

    @GetMapping("/api/admin/permission-folders")
    List<String> listChildFolders(@RequestParam String parentPath, @RequestParam(required = false) String afterPath,
                                  @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listChildFolders(parentPath, afterPath, size);
    }
}
