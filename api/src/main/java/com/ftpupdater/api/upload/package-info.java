/**
 * [업로드 모듈]
 * 누가 · 언제 · 무엇을 · 어디에 · 어떻게 파일을 올렸는지(또는 지웠는지) 기록하고 검색합니다. 이 프로그램의 핵심 모듈입니다.
 * 파일을 저장소(SFTP, S3)에 저장·내려받기·삭제하고, 저장소에 있는 파일 목록(DB)도 관리합니다.
 * 내려받기는 저장소를 바꾸지 않아서 기록 표에는 남기지 않고 서버 로그에만 남깁니다.
 *
 * 기록 원칙:
 *   - "누가"는 토큰에서, "어디서(IP)"는 접속 정보에서 서버가 직접 꺼냅니다. (클라이언트가 보낸 값을 믿지 않음)
 *   - "언제"는 서버 시각입니다.
 *   - 기록은 시작한 본인만 끝낼 수 있고, 한 번 끝난 기록은 바꿀 수 없습니다.
 *
 * 다른 모듈 사용: 없음 (common 의 오류 응답 모양만 씀)
 *
 * 안쪽 구조 (헥사고날):
 *   domain/                    UploadRecord, StoredFile 과 업무 규칙 (순수 자바)
 *   application/               유스케이스 구현 (UploadRecordService, FileCatalogService,
 *                              DownloadFileService, DeleteFileService) + 포트 정의
 *   adapter/in/web/            HTTP 요청 → 유스케이스 (UploadController, FileController)
 *   adapter/out/persistence/   유스케이스 → DB 저장 (JPA)
 *   adapter/out/sftp/          유스케이스 → 저장소(SFTP) 저장·읽기·삭제·훑기
 *   adapter/out/s3/            유스케이스 → 저장소(S3) 임시 주소 만들기·삭제·훑기
 */
@ApplicationModule(displayName = "업로드 (기록, 저장, 파일 목록)", allowedDependencies = {"common"})
package com.ftpupdater.api.upload;

import org.springframework.modulith.ApplicationModule;
