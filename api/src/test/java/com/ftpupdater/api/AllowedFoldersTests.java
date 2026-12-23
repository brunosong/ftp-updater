package com.ftpupdater.api;

import com.ftpupdater.api.common.request.UploadMode;
import com.ftpupdater.api.permission.AllowedFolder;
import com.ftpupdater.api.permission.AllowedFolders;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 여러 그룹에 속한 사람: 한 그룹의 접속으로 다른 그룹의 폴더에 올릴 수 없는지 확인합니다.
 */
class AllowedFoldersTests {

    @Test
    void 접속은_그_접속을_허용한_그룹의_폴더에서만_된다() {
        AllowedFolders folders = new AllowedFolders(List.of(
                new AllowedFolder("/영상", true, false, false, true),   // 영상팀: 트랜스코딩만
                new AllowedFolder("/문서", true, false, true, false))); // 문서팀: 일반만

        assertThat(folders.uploadModes()).containsExactly(UploadMode.NORMAL, UploadMode.TRANSCODING);
        assertThat(folders.allowsUpload("/영상/2026", UploadMode.TRANSCODING)).isTrue();
        assertThat(folders.allowsUpload("/문서", UploadMode.TRANSCODING)).isFalse();
        assertThat(folders.allowsUpload("/영상", UploadMode.NORMAL)).isFalse();
    }
}
