package com.ftpupdater.admin.event.domain;

/** [도메인] 목록 화면의 한 줄 */
public record EventTargetSummary(long id, String name, boolean enabled, String folderPath,
                                 boolean onNew, boolean onOverwrite, boolean onMove, boolean onDelete,
                                 String url, EventCounts counts) {
}
