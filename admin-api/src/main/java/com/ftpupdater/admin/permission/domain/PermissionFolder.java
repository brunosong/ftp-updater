package com.ftpupdater.admin.permission.domain;

/**
 * [도메인] 폴더 권한에 든 폴더. 그 아래 폴더에도 적용됩니다. 보기·내려받기는 언제나 됩니다.
 *
 * @param canUpload    올리기 (덮어쓰기 포함)
 * @param canChange    옮기기·삭제
 * @param folderExists 지금 파일 목록에 있는 폴더인지. 경로를 잘못 적은 것을 알아채라고 보여줍니다.
 */
public record PermissionFolder(String folderPath, boolean canUpload, boolean canChange, boolean folderExists) {
}
