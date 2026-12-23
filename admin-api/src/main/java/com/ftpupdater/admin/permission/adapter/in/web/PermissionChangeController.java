package com.ftpupdater.admin.permission.adapter.in.web;

import com.ftpupdater.admin.permission.application.port.in.BrowsePermissionUseCase;
import com.ftpupdater.admin.permission.domain.PermissionChange;
import com.ftpupdater.admin.permission.domain.PermissionChangeKind;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * [입력 어댑터] 그룹·권한 변경 기록 보기 API. 최근 것부터. 관리자 토큰만 들어올 수 있습니다.
 *
 *   GET /api/admin/permission-changes?kind=&groupId=&permissionId=&beforeId=&size=
 *       kind 는 GROUP(사용자 그룹 화면) 또는 FOLDER(폴더 권한 화면), 없으면 모두
 */
@RestController
class PermissionChangeController {

    private final BrowsePermissionUseCase browse;

    PermissionChangeController(BrowsePermissionUseCase browse) {
        this.browse = browse;
    }

    @GetMapping("/api/admin/permission-changes")
    List<PermissionChange> listChanges(@RequestParam(required = false) PermissionChangeKind kind,
                                       @RequestParam(required = false) Long groupId,
                                       @RequestParam(required = false) Long permissionId,
                                       @RequestParam(required = false) Long beforeId,
                                       @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size) {
        return browse.listChanges(kind, groupId, permissionId, beforeId, size);
    }
}
