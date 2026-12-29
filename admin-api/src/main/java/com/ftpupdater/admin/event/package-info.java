/**
 * [이벤트 모듈]
 * 파일이 바뀌면 어디로 어떻게 알릴지(보낼 곳) 정하고, 못 보낸 이벤트를 다시 보내게 하거나 버립니다.
 * 정하기만 합니다. 이벤트를 적고 실제로 보내는 일은 api 서버의 event 모듈이 같은 표를 읽어서 합니다. (docs/이벤트 보내기 방식.md)
 *
 * 안쪽 구조 (헥사고날):
 *   domain/                   보낼 곳, 설정, 헤더, 못 보낸·보낸 이벤트, 변경 기록, 빈칸 확인
 *   application/              ManageEventTargetService(만들기·바꾸기), HandleUnsentEventService(다시 보내기·버리기),
 *                             BrowseEventService(보기) + 포트 정의
 *   adapter/in/web/           HTTP 요청 → 유스케이스
 *   adapter/out/persistence/  DB
 *   adapter/out/crypto/       인증 키 암호화 (푸는 일은 api 서버만)
 */
@ApplicationModule(displayName = "이벤트 (알릴 곳 정하기)", allowedDependencies = {"common"})
package com.ftpupdater.admin.event;

import org.springframework.modulith.ApplicationModule;
