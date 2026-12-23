package com.ftpupdater.api.file.application.port.in;

/**
 * 폴더 트리의 폴더 한 개.
 *
 * @param path        경로 (예: /images/banner)
 * @param name        이름 (예: banner)
 * @param fileCount   이 폴더 바로 안의 파일 수 (하위 폴더 안의 파일은 세지 않음)
 * @param hasChildren 하위 폴더가 있는지 (트리에 펼침 표시를 보여줄지)
 */
public record FolderSummary(String path, String name, long fileCount, boolean hasChildren) {

    /** 파일 수를 0 으로 가린 것 (볼 권한이 없고 지나가기만 하는 폴더) */
    public FolderSummary withoutFileCount() {
        return new FolderSummary(path, name, 0, hasChildren);
    }
}
