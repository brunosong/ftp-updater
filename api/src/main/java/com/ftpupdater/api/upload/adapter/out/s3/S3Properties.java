package com.ftpupdater.api.upload.adapter.out.s3;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * S3 방식 오브젝트 스토리지 설정 (application.yml 의 app.s3). app.storage.type 이 s3 일 때만 씁니다.
 * 열쇠(access-key, secret-key)는 application-local.yaml 이나 환경변수에만 넣습니다.
 *
 * AWS S3, 네이버 클라우드 Object Storage, Cloudflare R2, MinIO 등 "S3 방식"이면 주소와 열쇠만 바꿔서 씁니다.
 *
 * @param endpoint        저장소 주소. AWS S3 면 비워 둠. 예: https://kr.object.ncloudstorage.com, http://localhost:9000(MinIO)
 * @param region          지역. 예: ap-northeast-2(AWS 서울), kr-standard(네이버 클라우드), us-east-1(MinIO)
 * @param bucket          버킷 이름 (파일을 담는 맨 위 통)
 * @param accessKey       열쇠 아이디
 * @param secretKey       열쇠 비밀값 (비밀값)
 * @param basePrefix      버킷 안에서 올릴 맨 위 폴더. 예: cdn (비우면 버킷 맨 위)
 * @param pathStyle       주소 모양. MinIO 는 true (http://주소/버킷/파일), AWS·네이버는 false
 * @param uploadUrlExpiry 임시 업로드 주소를 쓸 수 있는 시간
 */
@ConfigurationProperties("app.s3")
public record S3Properties(
        String endpoint,
        String region,
        String bucket,
        String accessKey,
        String secretKey,
        String basePrefix,
        boolean pathStyle,
        Duration uploadUrlExpiry) {
}
