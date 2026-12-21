package com.ftpupdater.api.upload.domain;

import java.time.Instant;

/**
 * [도메인] 저장소 점검 작업 하나 (초기 가져오기 또는 대사).
 *
 * 저장소가 아주 커도(1억 개) 끝낼 수 있게, 작업은 한 번에 다 하지 않고 "조각"으로 나눠 진행합니다.
 * 조각이 끝날 때마다 어디까지 봤는지(아래 "어디까지" 칸들)를 저장해서, 서버가 꺼졌다 켜져도 이어서 합니다.
 *
 * 범위(folderPath): null 이면 저장소 전체(하위 폴더까지), 있으면 그 폴더 바로 안의 파일과 하위 폴더 이름만.
 *   폴더 하나는 데스크톱 프로그램의 [이 폴더 불러오기]에서 씁니다. 하위 폴더는 그 폴더에 들어가서 다시 누릅니다.
 *
 * 이 작업 자체가 기록입니다: 누가(startedBy) · 언제(startedAt, finishedAt) · 어디를 · 몇 개를 보고 넣고 찾았나.
 * 초기 가져오기로 목록에 넣은 파일마다 기록(file_record)을 남기지는 않습니다. (아무도 올린 것이 아니라서)
 */
public class StorageScan {

    /** 같은 곳에서 이만큼 연달아 실패하면 멈춥니다 (FAILED) */
    public static final int MAX_FAILURES = 5;

    private final Long id;
    private final ScanKind kind;
    private final String folderPath;    // 어디를: null 이면 저장소 전체
    private final String startedBy;     // 누가: 관리자 아이디, 자동이면 "자동"
    private final Instant startedAt;

    private ScanStatus status;
    private ScanPhase phase;
    private Instant finishedAt;

    // ── 어디까지 봤나 ──
    private String storagePosition;     // 1단계: 저장소에서 마지막으로 본 자리 (저장소 어댑터가 정한 모양, null 이면 처음)
    private String listFolderPath;      // 2단계: 지금 보는 폴더 (null 이면 아직 시작 전)
    private String listAfterName;       // 2단계: 그 폴더에서 마지막으로 본 파일 이름 (null 이면 폴더 처음)

    // ── 얼마나 했나 ──
    private long scannedCount;          // 본 파일 수 (두 단계 합)
    private long importedCount;         // 목록에 넣은 파일 수 (가져오기만)
    private long mismatchCount;         // 찾은 어긋난 곳 수

    // ── 실패 ──
    private int failureCount;           // 연달아 실패한 횟수 (조각이 성공하면 0)
    private String lastError;

    public StorageScan(Long id, ScanKind kind, String folderPath, String startedBy, Instant startedAt, ScanStatus status, ScanPhase phase,
                       Instant finishedAt, String storagePosition, String listFolderPath, String listAfterName,
                       long scannedCount, long importedCount, long mismatchCount, int failureCount, String lastError) {
        this.id = id;
        this.kind = kind;
        this.folderPath = folderPath;
        this.startedBy = startedBy;
        this.startedAt = startedAt;
        this.status = status;
        this.phase = phase;
        this.finishedAt = finishedAt;
        this.storagePosition = storagePosition;
        this.listFolderPath = listFolderPath;
        this.listAfterName = listAfterName;
        this.scannedCount = scannedCount;
        this.importedCount = importedCount;
        this.mismatchCount = mismatchCount;
        this.failureCount = failureCount;
        this.lastError = lastError;
    }

    /** 새 작업 (아직 시작 전, 1단계 처음부터). folderPath 가 null 이면 저장소 전체 */
    public static StorageScan start(ScanKind kind, String folderPath, String startedBy, Instant now) {
        return new StorageScan(null, kind, folderPath, startedBy, now, ScanStatus.WAITING, ScanPhase.STORAGE_TO_LIST,
                null, null, null, null, 0, 0, 0, 0, null);
    }

    // ═════════════════════════ 진행 ═════════════════════════

    /** 조각 하나를 시작할 때 */
    public void markRunning() {
        status = ScanStatus.RUNNING;
    }

    /** 1단계에서 저장소를 여기까지 봤음 (position 이 null 이면 본 것이 없어서 그대로) */
    public void storageScannedUpTo(String position, int entryCount) {
        if (position != null) {
            storagePosition = position;
        }
        scannedCount += entryCount;
    }

    /** 1단계를 다 봤음. 대사는 2단계로, 가져오기는 끝 */
    public void finishStorageToList(Instant now) {
        if (kind == ScanKind.IMPORT) {
            finish(now);
            return;
        }
        phase = ScanPhase.LIST_TO_STORAGE;
    }

    /** 2단계에서 이 폴더의 이 파일까지 봤음 */
    public void listScannedUpTo(String folderPath, String afterName, int fileCount) {
        listFolderPath = folderPath;
        listAfterName = afterName;
        scannedCount += fileCount;
    }

    /** 2단계를 다 봤음 */
    public void finishListToStorage(Instant now) {
        finish(now);
    }

    public void addImported(int count) {
        importedCount += count;
    }

    public void addMismatches(int count) {
        mismatchCount += count;
    }

    /** 조각이 잘 끝남 → 연달아 실패한 횟수를 지움 */
    public void sliceSucceeded() {
        failureCount = 0;
        lastError = null;
    }

    /** 조각이 실패함. 여러 번 연달아 실패하면 멈춤 */
    public void sliceFailed(String error, Instant now) {
        failureCount++;
        lastError = error;
        if (failureCount >= MAX_FAILURES) {
            status = ScanStatus.FAILED;
            finishedAt = now;
        }
    }

    /** 저장소 전체를 보는 작업인가 (아니면 폴더 하나) */
    public boolean isWholeStorage() {
        return folderPath == null;
    }

    public boolean isFinished() {
        return status == ScanStatus.DONE || status == ScanStatus.FAILED;
    }

    private void finish(Instant now) {
        status = ScanStatus.DONE;
        finishedAt = now;
    }

    // ═════════════════════════ 읽기 ═════════════════════════

    public Long id() { return id; }
    public ScanKind kind() { return kind; }
    public String folderPath() { return folderPath; }
    public String startedBy() { return startedBy; }
    public Instant startedAt() { return startedAt; }
    public ScanStatus status() { return status; }
    public ScanPhase phase() { return phase; }
    public Instant finishedAt() { return finishedAt; }
    public String storagePosition() { return storagePosition; }
    public String listFolderPath() { return listFolderPath; }
    public String listAfterName() { return listAfterName; }
    public long scannedCount() { return scannedCount; }
    public long importedCount() { return importedCount; }
    public long mismatchCount() { return mismatchCount; }
    public int failureCount() { return failureCount; }
    public String lastError() { return lastError; }
}
