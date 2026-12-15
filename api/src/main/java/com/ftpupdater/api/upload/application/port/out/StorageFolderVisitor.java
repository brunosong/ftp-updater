package com.ftpupdater.api.upload.application.port.out;

import java.util.List;

/**
 * 저장소를 훑을 때 폴더 하나를 읽을 때마다 불리는 함수.
 * (저장소 전체를 메모리에 다 올리지 않고 폴더 단위로 처리하려고 씁니다)
 */
public interface StorageFolderVisitor {

    /**
     * @param folderPath 읽은 폴더 (예: /images/banner, 맨 위면 /)
     * @param files      그 폴더 바로 안의 파일들
     */
    void visit(String folderPath, List<StorageFileInfo> files);
}
