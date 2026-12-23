/**
 * [파일 모듈]
 * 서버에 어떤 파일이 있는지(목록 DB)와 실제 파일이 있는 저장소(SFTP, S3)를 맡습니다.
 * 목록 보기, 옮기기, 삭제는 이 모듈이 직접 하고, 올리기·내려받기·저장소 점검은 이 모듈의 공개 창구를 씁니다.
 *
 * 다른 모듈에 공개하는 것 (이 패키지 바로 아래):
 *   목록
 *     - FileCatalog            : 파일 하나 찾기, 넣기 (올리기·내려받기용)
 *     - FileCatalogForScan     : 많은 파일을 나눠서 견주기 (저장소 점검용)
 *     - StoredFile             : 목록의 파일 하나
 *     - FolderPaths, FilePathRules : 폴더 경로·파일 이름 규칙
 *   저장소
 *     - StorageContentPort     : 서버가 저장소에 저장·읽기 (중계)
 *     - DirectUploadPort       : 앱이 저장소에 바로 올리기 (S3 허가증 주소)
 *     - DirectDownloadPort     : 앱이 저장소에서 바로 받기 (S3 허가증 주소)
 *     - StorageFileStatePort   : 저장소의 파일이 지금 어떤 상태인지 묻기
 *     - StorageListingPort     : 저장소 훑어보기
 *   오류
 *     - StoredFileNotFoundException, FileStorageException, StorageBusyException
 *
 * 일부러 공개하지 않는 것: 저장소에서 지우기·옮기기, 목록에서 빼기·옮기기.
 *   다른 모듈이 부를 수 있으면 기록 없이 파일이 사라질 수 있습니다. 이 모듈만 하고 언제나 기록을 남깁니다.
 *
 * 다른 모듈 사용: 폴더 권한(permission 의 FolderAccess)을 먼저 확인하고, record 의 공개 창구(FileRecorder)로 기록을 남깁니다. (common 은 오류 응답, 요청한 사람)
 *
 * 안쪽 구조 (헥사고날):
 *   domain/                    PendingDelete (지우는 중인 파일)
 *   application/               FileListService, MoveService, DeleteFileService, PendingDeleteFinishService,
 *                              FileCatalogService(공개 창구 구현) + 포트 정의
 *   adapter/in/web/            HTTP 요청 → 유스케이스 (FileController)
 *   adapter/in/schedule/       1분마다 → 끊긴 삭제 마무리
 *   adapter/out/persistence/   유스케이스 → DB (파일·폴더 목록, 지우는 중인 파일)
 *   adapter/out/sftp/          저장소가 SFTP(NAS)일 때
 *   adapter/out/s3/            저장소가 S3 일 때
 */
@ApplicationModule(displayName = "파일 (목록·옮기기·삭제·저장소)", allowedDependencies = {"record", "permission", "common"})
package com.ftpupdater.api.file;

import org.springframework.modulith.ApplicationModule;
