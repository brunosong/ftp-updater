/**
 * [이벤트 모듈]
 * 파일이 새로 올라가거나 덮어써지거나 옮겨지거나 지워지면, 관리자가 등록해 둔 곳의 API 를 부릅니다.
 *
 * 지금 있는 것: 기록을 남길 때 "보낼 이벤트"를 함께 적기 (event_waiting).
 * 아직 없는 것: 보내는 워커, 관리자 화면. (docs/이벤트 표 설계.md)
 *
 * 다른 모듈에 공개하는 것: 없음. 기록 모듈이 공개한 FileRecordListener 를 구현해서 알림을 받습니다.
 * 그래서 올리기·옮기기·삭제 코드는 이벤트가 있는지 모릅니다.
 *
 * 다른 모듈 사용: record(기록), file(폴더 경로 규칙 FolderPaths 만), common(달 파티션)
 *
 * 안쪽 구조 (헥사고날):
 *   domain/                    EventTarget (보낼 곳), NewEvent (등록할 이벤트)
 *   application/               EventRegisterService + 포트 정의
 *   adapter/out/persistence/   보낼 곳 읽기, 이벤트 넣기, 보낸 이벤트 표의 달 파티션
 */
@ApplicationModule(displayName = "이벤트 (파일이 바뀌면 다른 시스템에 알리기)", allowedDependencies = {"record", "file", "common"})
package com.ftpupdater.api.event;

import org.springframework.modulith.ApplicationModule;
