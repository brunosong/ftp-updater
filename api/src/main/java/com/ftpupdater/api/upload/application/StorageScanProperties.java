package com.ftpupdater.api.upload.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 저장소 점검 설정 (application.yml 의 app.storage-scan).
 *
 * 조각 하나 = pageSize × pagesPerSlice 개 (기본 1,000 × 20 = 2만 개). 30초마다 한 조각.
 *   → 파일 1억 개면 1단계에 약 42시간. 저장소와 DB 에 부담을 조금씩만 주려고 일부러 천천히 합니다.
 *
 * @param pageSize           저장소·DB 에 한 번에 물어보는 개수 (S3 는 한 번에 1,000 개까지 줌)
 * @param pagesPerSlice      조각 하나에 몇 쪽을 볼지. 조각 하나는 트랜잭션 하나라서 너무 크면 DB 를 오래 잡음
 * @param recentChangeGrace  이 시간 안에 바뀐 파일은 건너뜀. 지금 올리는 중인 파일을 어긋남으로 잘못 알리지 않으려고
 *                           (저장소에는 막 들어왔는데 목록은 아직 안 고친 순간이 있음)
 * @param maxMismatchesPerScan 작업 하나에 저장할 어긋난 곳의 최대 수. 더 찾으면 수만 셉니다.
 *                           (가져오기 전에 대사를 돌리면 저장소의 모든 파일이 "목록에 없음"이 되어 1억 줄이 쌓일 수 있음)
 * @param mismatchKeepDays     어긋난 곳 알림을 며칠 둘지. 지난 것은 자동 대사를 시작할 때 지웁니다. (작업 줄 자체는 남김)
 */
@ConfigurationProperties("app.storage-scan")
public record StorageScanProperties(int pageSize, int pagesPerSlice, Duration recentChangeGrace,
                                    int maxMismatchesPerScan, int mismatchKeepDays) {
}
