/**
 * [기록 모듈]
 * "누가 · 언제 · 무엇을 · 어디에 · 어떻게" 했는지 남기고 찾습니다. 이 프로그램의 핵심 모듈입니다.
 *
 * 다른 모듈에 공개하는 것 (이 패키지 바로 아래):
 *   - FileRecorder       : 기록 남기기 (입력 포트)
 *   - FileRecordListener : 기록을 남긴 뒤 알려 줄 곳 (출력 포트, event 모듈이 구현)
 *   - FileRecord         : 기록 한 줄
 *   - FileAction         : 작업 종류 (올림, 덮어씀, 내려받음, 지움, 옮김)
 *   - FileRecordResponse : 기록을 HTTP 로 돌려줄 때의 모양
 *
 * 기록 원칙:
 *   - 성공한 작업만 한 줄씩 남기고, 남긴 기록은 바꾸거나 지우지 않습니다. 그래서 공개 창구에도 고치기·지우기가 없습니다.
 *   - "누가"는 토큰에서, "언제"는 서버 시각으로. 부르는 모듈이 그렇게 채워서 넘깁니다.
 *
 * 다른 모듈 사용: 없음 (common 의 오류 응답 모양만 씀). 이 모듈은 파일을 어떻게 올리고 받는지 모릅니다.
 *
 * 안쪽 구조 (헥사고날):
 *   application/               FileRecorderService(남기기), FileRecordService(검색) + 포트 정의
 *   adapter/in/web/            HTTP 요청 → 검색 (FileRecordController)
 *   adapter/out/persistence/   DB 저장·검색(JPA), 달 파티션 미리 만들기(FileRecordPartitionManager)
 */
@ApplicationModule(displayName = "기록 (누가·언제·무엇을·어디에·어떻게)", allowedDependencies = {"common"})
package com.ftpupdater.api.record;

import org.springframework.modulith.ApplicationModule;
