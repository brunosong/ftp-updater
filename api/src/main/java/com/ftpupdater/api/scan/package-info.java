/**
 * [저장소 점검 모듈]
 * 저장소(S3)에 실제로 있는 파일과 서버의 파일 목록(DB)을 견주어 봅니다.
 *   - 가져오기(IMPORT)  : 저장소에는 있는데 목록에 없는 파일을 목록에 넣음 (관리자의 초기 가져오기, 데스크톱의 [폴더 갱신])
 *   - 대사(RECONCILE)   : 어긋난 곳을 찾아 알리기만 함. 목록을 고치지 않음 (주 1회 자동, 관리자가 직접)
 *
 * 다른 모듈 사용:
 *   - file   : 저장소 훑어보기(StorageListingPort), 목록과 견주기·넣기(FileCatalogForScan)
 *   - permission : 폴더 권한 확인(FolderAccess)
 *   - common : 오류 응답
 * record 는 쓰지 않습니다. 점검으로 찾은 파일은 누가 올렸는지 알 수 없어서 기록을 지어내지 않습니다.
 *
 * 안쪽 구조 (헥사고날):
 *   domain/                    StorageScan(점검 작업), StorageMismatch(어긋난 곳) 등 (순수 자바)
 *   application/               StorageScanService(시작·보기), StorageScanRunner(한 조각 진행) + 포트 정의
 *   adapter/in/web/            StorageScanController(관리자), FolderImportController(데스크톱)
 *   adapter/in/schedule/       30초마다 한 조각, 주 1회 대사 시작
 *   adapter/out/persistence/   점검 작업과 어긋난 곳을 DB 에 저장
 */
@ApplicationModule(displayName = "저장소 점검 (가져오기·대사)", allowedDependencies = {"file", "permission", "common"})
package com.ftpupdater.api.scan;

import org.springframework.modulith.ApplicationModule;
