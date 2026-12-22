package com.ftpupdater.api.upload.adapter.out.s3;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;

/**
 * S3 저장소에 말을 거는 도구 두 개를 만듭니다. app.storage.type 이 s3 일 때만.
 * 파일 저장소(S3FileStorage)와 저장소 훑기(S3StorageListing)가 같이 씁니다.
 *
 *   S3Client    : 서버가 저장소에 직접 보내는 요청 (확인, 복사, 지우기, 읽기, 목록)
 *   S3Presigner : 허가증 주소 만들기 (저장소와 통신하지 않고 서명만)
 *
 * 서버가 꺼질 때 Spring 이 close() 를 불러 접속을 닫습니다.
 */
@Configuration
@ConditionalOnProperty(name = "app.storage.type", havingValue = "s3")
class S3ClientConfig {

    private static final Logger log = LoggerFactory.getLogger(S3ClientConfig.class);

    @Bean
    S3Client s3Client(S3Properties properties) {
        checkConfigured(properties);
        log.info("S3 저장소 사용: {} 버킷 {}", properties.endpoint(), properties.bucket());

        return S3Client.builder()
                .endpointOverride(URI.create(properties.endpoint()))
                .region(Region.of(properties.region()))
                .credentialsProvider(credentials(properties))
                // 주소 모양을 http://저장소/버킷/키 로. (기본값 http://버킷.저장소/키 는 로컬 SeaweedFS 에서 이름을 못 찾음)
                .forcePathStyle(true)
                // 새 SDK 는 요청마다 CRC 검사값을 붙이는데, AWS 가 아닌 S3 호환 저장소는 모르는 경우가 있어서
                // 저장소가 꼭 요구할 때만 붙이게 합니다.
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .build();
    }

    @Bean
    S3Presigner s3Presigner(S3Properties properties) {
        checkConfigured(properties);
        return S3Presigner.builder()
                .endpointOverride(URI.create(properties.endpoint()))
                .region(Region.of(properties.region()))
                .credentialsProvider(credentials(properties))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build();
    }

    private static StaticCredentialsProvider credentials(S3Properties properties) {
        return StaticCredentialsProvider.create(
                AwsBasicCredentials.create(properties.accessKey(), properties.secretKey()));
    }

    /** s3 를 고르고도 설정을 빠뜨렸으면 서버가 켜질 때 바로 알려 줍니다. (시크릿 키 값은 로그에 남기지 않음) */
    private static void checkConfigured(S3Properties properties) {
        if (isBlank(properties.endpoint()) || isBlank(properties.bucket())) {
            throw new IllegalStateException("S3 저장소 주소 또는 버킷 설정이 없습니다. (app.s3.endpoint, app.s3.bucket)");
        }
        String filesPrefix = properties.filesPrefix();
        if (!filesPrefix.isEmpty() && (filesPrefix.startsWith("/") || !filesPrefix.endsWith("/"))) {
            throw new IllegalStateException("app.s3.files-prefix 는 비우거나, files/ 처럼 / 로 시작하지 않고 / 로 끝나야 합니다: " + filesPrefix);
        }
        if (isBlank(properties.accessKey()) || isBlank(properties.secretKey())) {
            throw new IllegalStateException("S3 저장소 키 설정이 없습니다. (app.s3.access-key, app.s3.secret-key)");
        }
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
