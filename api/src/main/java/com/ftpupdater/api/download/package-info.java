/**
 * [내려받기 모듈]
 * 파일을 내려받게 해 주고, 그때마다 기록 모듈(record)에 "누가 · 언제 · 무엇을" 받았는지 남깁니다.
 *
 * 저장소 설정(app.storage.type)에 따라 두 가지 길이 있습니다.
 *   - s3   : 기록하고 허가증 주소 발급 → 앱이 저장소에서 바로 받음 (파일 내용이 이 서버를 지나가지 않음)
 *   - sftp : 서버가 저장소에서 읽어서 보냄(중계) → 기록
 *
 * 다른 모듈 사용:
 *   - file   : 목록에 있는 파일인지 확인(FileCatalog), 저장소에서 읽기(StorageContentPort), 허가증 주소(DirectDownloadPort)
 *   - record : 기록 남기기(FileRecorder)
 *   - permission : 폴더 권한 확인(FolderAccess)
 *   - common : 요청한 사람(Requester)
 * upload 모듈은 모릅니다. 올리는 방식이 바뀌어도 이 모듈은 그대로입니다.
 *
 * 안쪽 구조 (헥사고날):
 *   application/       DownloadFileService + 입력 포트
 *   adapter/in/web/    HTTP 요청 → 유스케이스 (바로: DirectDownloadController, 중계: RelayDownloadController)
 *   (DB 와 저장소는 file, record 모듈이 맡아서 adapter/out 이 없습니다)
 */
@ApplicationModule(displayName = "내려받기", allowedDependencies = {"file", "record", "permission", "common"})
package com.ftpupdater.api.download;

import org.springframework.modulith.ApplicationModule;
