package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.domain.StorageEntry;

import java.util.List;

/**
 * 저장소 훑기 한 쪽.
 *
 * @param entries      이번에 본 파일들 (이름순)
 * @param lastPosition 이번에 본 마지막 자리. 다음 쪽을 볼 때 그대로 넘김. 비어 있으면 null
 * @param hasMore      뒤에 더 있나
 */
public record StorageListingPage(List<StorageEntry> entries, String lastPosition, boolean hasMore) {
}
