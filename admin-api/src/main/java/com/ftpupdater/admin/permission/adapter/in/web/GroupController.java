package com.ftpupdater.admin.permission.adapter.in.web;

import com.ftpupdater.admin.common.request.OperatorReader;
import com.ftpupdater.admin.permission.application.port.in.BrowsePermissionUseCase;
import com.ftpupdater.admin.permission.application.port.in.ManageGroupUseCase;
import com.ftpupdater.admin.permission.domain.FolderPermission;
import com.ftpupdater.admin.permission.domain.GroupMember;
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
 * [입력 어댑터] 사용자 그룹 API. 관리자 토큰만 들어올 수 있습니다. (SecurityConfig 가 모든 주소를 막음)
 *
 *   GET  /api/admin/permission-groups?afterName=&size=                그룹 목록
 *   GET  /api/admin/permission-groups/{id}                            그룹 하나
 *   POST /api/admin/permission-groups                                 만들기 {"name"}
 *   POST /api/admin/permission-groups/{id}/rename                     이름 바꾸기 {"name"}
 *   POST /api/admin/permission-groups/{id}/delete                     지우기 (사람이 없을 때만)
 *   GET  /api/admin/permission-groups/of-user?username=&afterName=    이 사람이 속한 그룹
 *   GET  /api/admin/permission-groups/{id}/members?afterUsername=     그룹의 사람
 *   POST /api/admin/permission-groups/{id}/members                    넣기 {"username"}
 *   POST /api/admin/permission-groups/{id}/members/remove             빼기 {"username"}
 *   GET  /api/admin/permission-groups/{id}/permissions?afterName=     그룹이 가진 폴더 권한
 *   POST /api/admin/permission-groups/{id}/permissions                주기 {"permissionId"}
 *   POST /api/admin/permission-groups/{id}/permissions/remove         빼기 {"permissionId"}
 */
@RestController
class GroupController {

    private static final String GROUPS = "/api/admin/permission-groups";

    private final BrowsePermissionUseCase browse;
    private final ManageGroupUseCase manage;

    GroupController(BrowsePermissionUseCase browse, ManageGroupUseCase manage) {
        this.browse = browse;
        this.manage = manage;
    }

    // ───────── 그룹 ─────────

    @GetMapping(GROUPS)
    List<PermissionGroup> listGroups(@RequestParam(required = false) String afterName,
                                     @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listGroups(afterName, size);
    }

    @GetMapping(GROUPS + "/{groupId}")
    PermissionGroup getGroup(@PathVariable long groupId) {
        return browse.getGroup(groupId);
    }

    @PostMapping(GROUPS)
    @ResponseStatus(HttpStatus.CREATED)
    PermissionGroup createGroup(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest,
                                @RequestBody @Valid PermissionRequests.Name request) {
        return manage.createGroup(OperatorReader.read(jwt, httpRequest), request.name().strip());
    }

    @PostMapping(GROUPS + "/{groupId}/rename")
    PermissionGroup renameGroup(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long groupId,
                                @RequestBody @Valid PermissionRequests.Name request) {
        return manage.renameGroup(OperatorReader.read(jwt, httpRequest), groupId, request.name().strip());
    }

    @PostMapping(GROUPS + "/{groupId}/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteGroup(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long groupId) {
        manage.deleteGroup(OperatorReader.read(jwt, httpRequest), groupId);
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

    // ───────── 그룹이 가진 폴더 권한 ─────────

    @GetMapping(GROUPS + "/{groupId}/permissions")
    List<FolderPermission> listPermissions(@PathVariable long groupId, @RequestParam(required = false) String afterName,
                                           @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listPermissionsOfGroup(groupId, afterName, size);
    }

    @PostMapping(GROUPS + "/{groupId}/permissions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void grantPermission(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long groupId,
                         @RequestBody @Valid PermissionRequests.Grant request) {
        manage.grantPermission(OperatorReader.read(jwt, httpRequest), groupId, request.permissionId());
    }

    @PostMapping(GROUPS + "/{groupId}/permissions/remove")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void revokePermission(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest, @PathVariable long groupId,
                          @RequestBody @Valid PermissionRequests.Grant request) {
        manage.revokePermission(OperatorReader.read(jwt, httpRequest), groupId, request.permissionId());
    }
}
