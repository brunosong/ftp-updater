/**
 * [이벤트 모듈]
 * 파일이 새로 올라가거나 덮어써지거나 옮겨지거나 지워지면, 관리자가 등록해 둔 곳의 API 를 부릅니다.
 *
 *   1) 적기: 기록을 남길 때 같은 트랜잭션에서 "보낼 이벤트"를 적습니다. (EventRegisterService)
 *   2) 보내기: 워커가 5초마다 꺼내 한꺼번에 보냅니다. (EventSendService)
 *   3) 시험 보내기: 관리자가 누르면 가짜 이벤트 하나를 바로 보내 봅니다. (EventTestService)
 * 보낼 곳을 정하고 못 보낸 것을 다루는 일은 관리자 서버(admin-api)의 event 모듈이 합니다. (docs/이벤트 보내기 방식.md)
 *
 * 다른 모듈에 공개하는 것: 없음. 기록 모듈이 공개한 FileRecordListener 를 구현해서 알림을 받습니다.
 * 그래서 올리기·옮기기·삭제 코드는 이벤트가 있는지 모릅니다.
 *
 * 다른 모듈 사용: record(기록), file(폴더 경로 규칙 FolderPaths 만), common(달 파티션, 요청한 사람)
 *
 * 안쪽 구조 (헥사고날):
 *   domain/                    EventTarget (언제 보내나), SendTarget (어디로, 어떤 모양으로), 빈칸 채우기, 다시 보낼 시각
 *   application/               EventRegisterService, EventSendService, EventTestService + 포트 정의
 *   adapter/in/schedule/       5초마다 → 보내기
 *   adapter/in/web/            관리자의 시험 보내기
 *   adapter/out/http/          HTTP 로 보내기, 암호화된 인증 키 풀기
 *   adapter/out/persistence/   보낼 곳 읽기, 이벤트 넣기·꺼내기, 보낸 이벤트 표의 달 파티션
 */
@ApplicationModule(displayName = "이벤트 (파일이 바뀌면 다른 시스템에 알리기)", allowedDependencies = {"record", "file", "common"})
package com.ftpupdater.api.event;

import org.springframework.modulith.ApplicationModule;
