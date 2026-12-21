package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.domain.StorageEntry;

import java.util.List;

/**
 * 저장소 훑기 한 쪽.
 *
 * @param entries         이번에 본 파일들 (이름순)
 * @param childFolderPaths 이번에 본 하위 폴더 경로들 (폴더 하나만 볼 때만. 저장소 전체를 볼 때는 비어 있음)
 * @param lastPosition    이번에 본 마지막 자리. 다음 쪽을 볼 때 그대로 넘김. 본 것이 없으면 null
 * @param hasMore         뒤에 더 있나
 */
public record StorageListingPage(List<StorageEntry> entries, List<String> childFolderPaths, String lastPosition,
                                 boolean hasMore) {
}
