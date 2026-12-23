package com.ftpupdater.api.permission.application.port.out;

import com.ftpupdater.api.permission.AllowedFolder;

import java.util.List;

/**
 * [출력 포트] 한 사람이 속한 모든 그룹의 권한에 든 폴더 읽기.
 */
public interface LoadAllowedFoldersPort {

    List<AllowedFolder> findByUsername(String username);
}
