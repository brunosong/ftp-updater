/**
 * [업로드 모듈]
 * 파일을 올리고, 내려받고, 저장소를 점검합니다. 올리고 받을 때마다 기록 모듈(record)에 기록을 남깁니다.
 * (내려받기와 저장소 점검은 곧 따로 모듈로 나눕니다. docs/설계-결정-기록.md D35)
 *
 * 저장소와 올리는 길은 설정(app.storage.type, app.storage.upload-via)으로 고릅니다.
 *   - 올리기  : sftp → 서버가 받아서 저장소에 저장 → 목록 고침 → 기록 (중계)
 *               s3   → 서버가 허가증 주소 발급 → 앱이 저장소의 받는 자리에 직접 올림
 *                      → 완료 요청 → 서버가 저장소에서 확인하고 진짜 자리로 옮김 → 목록 고침 → 기록
 *               s3 + upload-via: ftp → 서버가 받아서 업체 FTP 서버로 보냄 (트랜스코딩이 되는 길) → 목록 고침 → 기록
 *   - 내려받기: s3 → 기록하고 허가증 주소 발급 → 앱이 저장소에서 바로 받음
 *               sftp → 서버가 저장소에서 읽어서 보냄 → 기록
 *
 * 다른 모듈 사용:
 *   - file   : 파일 목록(FileCatalog)과 저장소(StorageContentPort, DirectUploadPort 등)
 *   - record : 기록 남기기(FileRecorder)
 *   - common : 오류 응답, 요청한 사람(Requester)
 *
 * 안쪽 구조 (헥사고날):
 *   domain/                    PendingUpload(올리는 중), StorageScan(점검 작업) 등 (순수 자바)
 *   application/               UploadFileService, DirectUploadService, PendingUploadCleanupService,
 *                              DownloadFileService, StorageScanService 등 + 포트 정의
 *   adapter/in/web/            HTTP 요청 → 유스케이스 (중계: Relay..., 바로: Direct...)
 *   adapter/in/schedule/       정해진 시각 → 완료하지 않은 올리기 정리, 저장소 점검
 *   adapter/out/persistence/   유스케이스 → DB 저장 (JPA)
 *   adapter/out/ftp/           유스케이스 → 업체 FTP 업로드 서버로 보내기 (올리기만)
 */
@ApplicationModule(displayName = "업로드 (올리기·내려받기·저장소 점검)", allowedDependencies = {"file", "record", "common"})
package com.ftpupdater.api.upload;

import org.springframework.modulith.ApplicationModule;
