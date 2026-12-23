package com.ftpupdater.admin.permission.adapter.in.web;

import com.ftpupdater.admin.common.request.OperatorReader;
import com.ftpupdater.admin.permission.application.port.in.BrowsePermissionUseCase;
import com.ftpupdater.admin.permission.application.port.in.ManagePermissionUseCase;
import com.ftpupdater.admin.permission.domain.GroupFolder;
import com.ftpupdater.admin.permission.domain.GroupMember;
import com.ftpupdater.admin.permission.domain.PermissionChange;
import com.ftpupdater.admin.permission.domain.PermissionChangeKind;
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
 * [입력 어댑터] 그룹과 폴더 권한 API. 관리자 토큰만 들어올 수 있습니다. (SecurityConfig 가 모든 주소를 막음)
 *
 *   GET  /api/admin/permission-groups?afterName=&size=                그룹 목록
 *   POST /api/admin/permission-groups                                 만들기 {"name"}
 *   POST /api/admin/permission-groups/{id}/rename                     이름 바꾸기 {"name"}
 *   POST /api/admin/permission-groups/{id}/delete                     지우기 (사람이 없을 때만)
 *   POST /api/admin/permission-groups/{id}/upload-modes               올릴 때 쓸 수 있는 접속 {"allowNormal","allowTranscoding"}
 *   GET  /api/admin/permission-groups/of-user?username=&afterName=    이 사람이 속한 그룹
 *   GET  /api/admin/permission-groups/{id}/members?afterUsername=     그룹의 사람
 *   POST /api/admin/permission-groups/{id}/members                    넣기 {"username"}
 *   POST /api/admin/permission-groups/{id}/members/remove             빼기 {"username"}
 *   GET  /api/admin/permission-groups/{id}/folders?afterPath=         그룹에 허용한 폴더
 *   POST /api/admin/permission-groups/{id}/folders                    허용하거나 바꾸기 {"folderPath","canUpload","canChange"}
 *   POST /api/admin/permission-groups/{id}/folders/remove             빼기 {"folderPath"}
 *   GET  /api/admin/permission-changes?kind=&groupId=&beforeId=       변경 기록 (최근 것부터). kind 는 GROUP 또는 FOLDER, 없으면 모두
 */
@RestController
class PermissionController {

    private static final String GROUPS = "/api/admin/permission-groups";

    private final BrowsePermissionUseCase browse;
    private final ManagePermissionUseCase manage;

    PermissionController(BrowsePermissionUseCase browse, ManagePermissionUseCase manage) {
        this.browse = browse;
        this.manage = manage;
    }

    // ───────── 그룹 ─────────

    @GetMapping(GROUPS)
    List<PermissionGroup> listGroups(@RequestParam(required = false) String afterName,
                                     @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listGroups(afterName, size);
    }

    @PostMapping(GROUPS)
    @ResponseStatus(HttpStatus.CREATED)
    PermissionGroup createGroup(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest,
                                @RequestBody @Valid PermissionRequests.GroupName request) {
        return manage.createGroup(OperatorReader.read(jwt, httpRequest), request.name().strip());
    }

    @PostMapping(GROUPS + "/{groupId}/rename")
    PermissionGroup renameGroup(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long groupId,
                                @RequestBody @Valid PermissionRequests.GroupName request) {
        return manage.renameGroup(OperatorReader.read(jwt, httpRequest), groupId, request.name().strip());
    }

    @PostMapping(GROUPS + "/{groupId}/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteGroup(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long groupId) {
        manage.deleteGroup(OperatorReader.read(jwt, httpRequest), groupId);
    }

    @PostMapping(GROUPS + "/{groupId}/upload-modes")
    PermissionGroup changeUploadModes(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest,
                                      @PathVariable long groupId,
                                      @RequestBody @Valid PermissionRequests.UploadModes request) {
        return manage.changeUploadModes(OperatorReader.read(jwt, httpRequest), groupId,
                request.allowNormal(), request.allowTranscoding());
    }

    // ───────── 사람 ─────────

    @GetMapping(GROUPS + "/of-user")
    List<PermissionGroup> listGroupsOfUser(@RequestParam String username, @RequestParam(required = false) String afterName,
                                           @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listGroupsOfUser(username, afterName, size);
    }

    @GetMapping(GROUPS + "/{groupId}/members")
    List<GroupMember> listMembers(@PathVariable long groupId, @RequestParam(required = false) String afterUsername,
                                  @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listMembers(groupId, afterUsername, size);
    }

    @PostMapping(GROUPS + "/{groupId}/members")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void addMember(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long groupId,
                   @RequestBody @Valid PermissionRequests.Member request) {
        manage.addMember(OperatorReader.read(jwt, httpRequest), groupId, request.username().strip());
    }

    @PostMapping(GROUPS + "/{groupId}/members/remove")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeMember(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long groupId,
                      @RequestBody @Valid PermissionRequests.Member request) {
        manage.removeMember(OperatorReader.read(jwt, httpRequest), groupId, request.username());
    }

    // ───────── 폴더 ─────────

    @GetMapping(GROUPS + "/{groupId}/folders")
    List<GroupFolder> listFolders(@PathVariable long groupId, @RequestParam(required = false) String afterPath,
                                  @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listFolders(groupId, afterPath, size);
    }

    @PostMapping(GROUPS + "/{groupId}/folders")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void allowFolder(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long groupId,
                     @RequestBody @Valid PermissionRequests.Folder request) {
        manage.allowFolder(OperatorReader.read(jwt, httpRequest), groupId,
                request.folderPath(), request.canUpload(), request.canChange());
    }

    @PostMapping(GROUPS + "/{groupId}/folders/remove")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void disallowFolder(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long groupId,
                        @RequestBody @Valid PermissionRequests.Folder request) {
        manage.disallowFolder(OperatorReader.read(jwt, httpRequest), groupId, request.folderPath());
    }

    // ───────── 변경 기록 ─────────

    @GetMapping("/api/admin/permission-changes")
    List<PermissionChange> listChanges(@RequestParam(required = false) PermissionChangeKind kind,
                                       @RequestParam(required = false) Long groupId,
                                       @RequestParam(required = false) Long beforeId,
                                       @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listChanges(kind, groupId, beforeId, size);
    }
}
