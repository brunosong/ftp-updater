/**
 * [업로드 모듈]
 * 파일을 올립니다. 올릴 때마다 기록 모듈(record)에 "누가 · 언제 · 무엇을" 올렸는지 남깁니다.
 *
 * 저장소는 설정(app.storage.type)으로, 접속(일반/트랜스코딩)은 사용자가 고릅니다.
 *   - 일반       : sftp → 서버가 받아서 저장소에 저장 → 목록 고침 → 기록 (중계)
 *               s3   → 서버가 허가증 주소 발급 → 앱이 저장소의 받는 자리에 직접 올림
 *                      → 완료 요청 → 서버가 저장소에서 확인하고 진짜 자리로 옮김 → 목록 고침 → 기록
 *   - 트랜스코딩 : 설정 app.ftp.direct-from-client 로 둘 중 하나
 *               true  → 앱이 업체 FTP 로 직접 올림 → 완료 요청 → 서버가 저장소에서 확인 → 목록 고침 → 기록
 *               false → 서버가 받아서 업체 FTP 서버로 보냄 → 목록 고침 → 기록
 *
 * 다른 모듈 사용:
 *   - file   : 파일 목록(FileCatalog)과 저장소(StorageContentPort, DirectUploadPort 등)
 *   - record : 기록 남기기(FileRecorder)
 *   - permission : 폴더 권한 확인(FolderAccess)
 *   - common : 오류 응답, 요청한 사람(Requester)
 *
 * 안쪽 구조 (헥사고날):
 *   domain/                    PendingUpload·PendingFtpUpload(올리는 중), FtpConnection (순수 자바)
 *   application/               UploadFileService, DirectUploadService, ListUploadModesService, PendingUploadCleanupService,
 *                              FtpDirectUploadService, FtpUploadSettleService + 포트 정의
 *   adapter/in/web/            HTTP 요청 → 유스케이스 (중계: Relay..., 바로: Direct..., FTP 직접: FtpDirect...)
 *   adapter/in/schedule/       정해진 시각 → 완료하지 않은 올리기 정리, 완료를 못 알린 FTP 올리기 기록
 *   adapter/out/persistence/   유스케이스 → DB 저장 (JPA)
 *   adapter/out/ftp/           유스케이스 → 업체 FTP 업로드 서버로 보내기, 앱에 접속 정보 주기
 */
@ApplicationModule(displayName = "올리기", allowedDependencies = {"file", "record", "permission", "common"})
package com.ftpupdater.api.upload;

import org.springframework.modulith.ApplicationModule;
