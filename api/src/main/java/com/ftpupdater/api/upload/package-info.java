/**
 * [업로드 모듈]
 * 파일을 올리고, 내려받고, 옮기고, 지웁니다. 그때마다 기록 모듈(record)에 "누가 · 언제 · 무엇을 · 어디에 · 어떻게" 를 남깁니다.
 *
 * 저장소는 설정(app.storage.type)으로 고릅니다: sftp(NAS) 또는 s3(오브젝트 스토리지)
 *   - 목록    : 서버 DB 에서 읽음 (저장소에 직접 묻지 않음)
 *   - 올리기  : sftp → 서버가 받아서 저장소에 저장 → 목록 DB 고침 → 기록 (중계)
 *               s3   → 서버가 허가증 주소 발급 → 앱이 저장소의 받는 자리에 직접 올림
 *                      → 완료 요청 → 서버가 저장소에서 확인하고 진짜 자리로 옮김 → 목록 DB 고침 → 기록
 *               s3 + upload-via: ftp → 서버가 받아서 업체 FTP 서버로 보냄 (트랜스코딩이 되는 길) → 목록 DB 고침 → 기록
 *   - 내려받기: s3 → 기록하고 허가증 주소 발급 → 앱이 저장소에서 바로 받음
 *               sftp → 서버가 저장소에서 읽어서 보냄 → 기록
 *   - 삭제    : 서버가 저장소에서 지움 → 목록 DB 고침 → 기록
 *
 * 기록 원칙:
 *   - "누가"는 토큰에서, "어디서(IP)"는 접속 정보에서 서버가 직접 꺼냅니다. (클라이언트가 보낸 값을 믿지 않음)
 *   - "언제"는 서버 시각입니다.
 *   - 성공한 작업만 한 줄씩 남기고, 남긴 기록은 바꾸지 않습니다. (실패는 서버 로그에 남음)
 *
 * 다른 모듈 사용: record 의 공개 창구(FileRecorder)로 기록을 남깁니다. (common 은 오류 응답 모양만)
 *
 * 안쪽 구조 (헥사고날):
 *   domain/                    StoredFile(목록의 파일), PendingUpload, PendingDelete, StorageScan 등 (순수 자바)
 *   application/               유스케이스 구현 (FileListService, UploadFileService, DirectUploadService,
 *                              PendingUploadCleanupService, DownloadFileService, DeleteFileService,
 *                              MoveService 등) + 포트 정의
 *   adapter/in/web/            HTTP 요청 → 유스케이스 (FileController, DirectUploadController 등)
 *   adapter/in/schedule/       정해진 시각 → 유스케이스 (완료하지 않은 직접 올리기 정리)
 *   adapter/out/persistence/   유스케이스 → DB 저장 (JPA)
 *   adapter/out/sftp/          유스케이스 → 저장소(SFTP) 저장·읽기·삭제
 *   adapter/out/ftp/           유스케이스 → 업체 FTP 업로드 서버로 보내기 (올리기만)
 *   adapter/out/s3/            유스케이스 → 저장소(S3) 허가증 주소·확인·옮기기·읽기·삭제
 */
@ApplicationModule(displayName = "업로드 (파일 올리기·내려받기·옮기기·삭제)", allowedDependencies = {"record", "common"})
package com.ftpupdater.api.upload;

import org.springframework.modulith.ApplicationModule;
