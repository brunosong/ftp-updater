package com.ftpupdater.api.upload.adapter.out.s3;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * S3 저장소 설정 (application.yml 의 app.s3). app.storage.type 이 s3 일 때만 씁니다.
 * 시크릿 키는 application-local.yaml 이나 환경변수(S3_SECRET_KEY)에만 넣습니다.
 *
 * @param endpoint        저장소 주소 (예: http://localhost:8333). 허가증 주소에 그대로 들어가므로 사용자 PC 에서 보이는 주소
 * @param region          지역 (AWS 는 실제 지역, SeaweedFS·MinIO 는 아무 값이나 같게)
 * @param bucket          파일을 넣을 버킷 (미리 만들어 둬야 함)
 * @param filesPrefix     진짜 파일을 두는 앞머리. 비우거나 / 로 끝나게 (예: files/). FTP 로 올리면 app.ftp.base-path 와 같은 곳
 * @param accessKey       저장소 계정 이름
 * @param secretKey       저장소 계정 비밀키 (비밀값)
 * @param uploadUrlExpiry 올리기 주소를 쓸 수 있는 시간
 * @param downloadUrlExpiry 내려받기 주소로 받기를 시작할 수 있는 시간
 */
@ConfigurationProperties("app.s3")
public record S3Properties(
        String endpoint,
        String region,
        String bucket,
        String filesPrefix,
        String accessKey,
        String secretKey,
        Duration uploadUrlExpiry,
        Duration downloadUrlExpiry) {
}
