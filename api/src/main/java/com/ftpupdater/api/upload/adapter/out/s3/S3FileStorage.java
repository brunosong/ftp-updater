package com.ftpupdater.api.upload.adapter.out.s3;

import com.ftpupdater.api.upload.application.port.out.DirectUploadPort;
import com.ftpupdater.api.upload.application.port.out.DirectUploadTarget;
import com.ftpupdater.api.upload.application.port.out.FileStorageException;
import com.ftpupdater.api.upload.application.port.out.FileStoragePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.S3Object;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.util.OptionalLong;

/**
 * [출력 어댑터] 파일 저장소를 S3(오브젝트 스토리지)로 구현합니다. (AWS SDK for Java v2)
 * app.storage.type 이 s3 일 때만 만들어집니다. (sftp 이면 SftpFileStorage)
 *
 * 두 가지 일을 합니다.
 *   - DirectUploadPort : 앱이 저장소에 직접 올리는 일. 허가증 주소 만들기, 올라온 파일 확인, 진짜 자리로 옮기기
 *   - FileStoragePort  : 서버가 대신 하는 일. 내려받기(읽기), 지우기, 옮기기
 *                        (내려받기도 나중에 허가증 주소로 바꿀 예정. 지금은 서버를 지나감)
 *
 * 저장소 안의 이름(키) 규칙. 두 곳을 앞머리로 나눠서 사용자의 폴더 이름과 절대 겹치지 않게 합니다.
 *   files/배포/a.zip        진짜 파일. 폴더 /배포 의 a.zip  (맨 위 폴더 / 의 a.zip 은 files/a.zip)
 *   incoming/{업로드번호}    받는 자리. 앱이 직접 올리는 곳. 서버가 확인한 뒤 진짜 자리로 옮기고 지움
 *
 * 허가증 주소의 원리와 실험: 위키 "Presigned URL (허가증 주소)", docs/파일-전송-구조.md 3장
 */
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "s3")
class S3FileStorage implements FileStoragePort, DirectUploadPort, DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(S3FileStorage.class);

    private static final String FILES_PREFIX = "files/";
    private static final String INCOMING_PREFIX = "incoming/";

    private final S3Properties properties;
    private final S3Client s3Client;       // 서버가 저장소에 직접 보내는 요청 (확인, 복사, 지우기, 읽기)
    private final S3Presigner presigner;   // 허가증 주소 만들기 (저장소와 통신하지 않고 서명만)

    S3FileStorage(S3Properties properties) {
        checkConfigured(properties);
        this.properties = properties;

        StaticCredentialsProvider credentials = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(properties.accessKey(), properties.secretKey()));
        URI endpoint = URI.create(properties.endpoint());
        Region region = Region.of(properties.region());

        this.s3Client = S3Client.builder()
                .endpointOverride(endpoint)
                .region(region)
                .credentialsProvider(credentials)
                // 주소 모양을 http://저장소/버킷/키 로. (기본값 http://버킷.저장소/키 는 로컬 SeaweedFS 에서 이름을 못 찾음)
                .forcePathStyle(true)
                // 새 SDK 는 요청마다 CRC 검사값을 붙이는데, AWS 가 아닌 S3 호환 저장소는 모르는 경우가 있어서
                // 저장소가 꼭 요구할 때만 붙이게 합니다.
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .build();

        this.presigner = S3Presigner.builder()
                .endpointOverride(endpoint)
                .region(region)
                .credentialsProvider(credentials)
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build();

        log.info("S3 저장소 사용: {} 버킷 {}", properties.endpoint(), properties.bucket());
    }

    /** s3 를 고르고도 설정을 빠뜨렸으면 서버가 켜질 때 바로 알려 줍니다. (시크릿 키 값은 로그에 남기지 않음) */
    private static void checkConfigured(S3Properties properties) {
        if (isBlank(properties.endpoint()) || isBlank(properties.bucket())) {
            throw new IllegalStateException("S3 저장소 주소 또는 버킷 설정이 없습니다. (app.s3.endpoint, app.s3.bucket)");
        }
        if (isBlank(properties.accessKey()) || isBlank(properties.secretKey())) {
            throw new IllegalStateException("S3 저장소 키 설정이 없습니다. (app.s3.access-key, app.s3.secret-key)");
        }
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    /** 서버가 꺼질 때 저장소 접속을 닫습니다. */
    @Override
    public void destroy() {
        s3Client.close();
        presigner.close();
    }

    // ═════════════════════════ 직접 올리기 (DirectUploadPort) ═════════════════════════

    /**
     * 받는 자리(incoming/{업로드번호})에 PUT 할 수 있는 허가증 주소를 만듭니다.
     *
     * 주소에 서명으로 묶이는 것: 버킷과 키(받는 자리), 방법(PUT), 만든 시각과 유효 시간, 크기(Content-Length).
     * 그래서 앱은 이 자리에, 이 크기만, 유효 시간 안에만 올릴 수 있습니다. 진짜 파일 자리에는 올릴 수 없습니다.
     */
    @Override
    public DirectUploadTarget createUploadTarget(String uploadId, long fileSize) {
        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(properties.bucket())
                .key(incomingKey(uploadId))
                .contentLength(fileSize)
                .build();

        PresignedPutObjectRequest presigned = presigner.presignPutObject(builder -> builder
                .signatureDuration(properties.uploadUrlExpiry())
                .putObjectRequest(putRequest));

        return new DirectUploadTarget(presigned.url().toString(), presigned.expiration());
    }

    /** 받는 자리에 올라온 파일의 크기. 저장소에 직접 물어봅니다. (HEAD 요청, 내용은 받지 않음) */
    @Override
    public OptionalLong findReceivedSize(String uploadId) {
        try {
            HeadObjectResponse head = s3Client.headObject(builder -> builder
                    .bucket(properties.bucket())
                    .key(incomingKey(uploadId)));
            return OptionalLong.of(head.contentLength());
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return OptionalLong.empty();
            }
            throw storageError("올라온 파일을 확인하지 못했습니다", e);
        } catch (SdkException e) {
            throw storageError("올라온 파일을 확인하지 못했습니다", e);
        }
    }

    /**
     * 받는 자리 → 진짜 자리. S3 에는 "이름 바꾸기"가 없어서 복사한 뒤 받는 자리를 지웁니다.
     * 복사는 저장소 안에서 일어나서 파일 내용이 이 서버를 지나가지 않습니다.
     */
    @Override
    public void moveIntoPlace(String uploadId, String folderPath, String fileName) {
        String targetKey = fileKey(folderPath, fileName);
        moveObject(incomingKey(uploadId), targetKey);
        log.info("S3 직접 올리기 → 진짜 자리: {}", targetKey);
    }

    @Override
    public void deleteReceived(String uploadId) {
        deleteObject(incomingKey(uploadId));
    }

    // ═════════════════════════ 서버가 대신 하는 일 (FileStoragePort) ═════════════════════════

    /** S3 저장소는 서버로 받아서 저장하는 중계 올리기를 하지 않습니다. 앱은 직접 올리기를 씁니다. */
    @Override
    public long save(String folderPath, String fileName, InputStream content) {
        throw new FileStorageException("S3 저장소는 직접 올리기(POST /api/uploads)로만 올릴 수 있습니다.");
    }

    /** 파일 내용을 저장소에서 읽는 대로 out 으로 흘려보냅니다. (메모리에 다 올리지 않음) */
    @Override
    public void read(String folderPath, String fileName, OutputStream out) {
        String key = fileKey(folderPath, fileName);
        try {
            s3Client.getObject(builder -> builder.bucket(properties.bucket()).key(key),
                    ResponseTransformer.toOutputStream(out));
        } catch (SdkException e) {
            throw storageError("파일을 읽지 못했습니다: " + key, e);
        }
    }

    @Override
    public void delete(String folderPath, String fileName) {
        deleteObject(fileKey(folderPath, fileName));
    }

    /**
     * folderPath 안의 name(파일 또는 폴더)을 targetFolderPath 안으로 옮깁니다.
     *
     * S3 에는 폴더도 이름 바꾸기도 없습니다. 폴더 = "같은 앞머리를 가진 파일들"이라서,
     * 폴더를 옮기면 안의 파일을 하나씩 복사하고 지웁니다. 저장소가 1,000개씩 나눠서 알려 주므로
     * 파일이 아주 많아도 한 번에 메모리에 올리지 않습니다.
     *
     * 알고 쓰는 한계: 파일이 많으면 오래 걸리고, 중간에 실패하면 일부만 옮겨진 채로 남습니다.
     * 해결책은 저장소 이름을 경로가 아니라 바뀌지 않는 번호(UUID)로 하고 옮기기는 DB 만 바꾸는 것입니다.
     * (docs/파일-전송-구조.md 3-4, 다음 단계)
     */
    @Override
    public void move(String folderPath, String name, String targetFolderPath) {
        String sourceFileKey = fileKey(folderPath, name);
        if (objectExists(sourceFileKey)) {
            moveOneFile(sourceFileKey, fileKey(targetFolderPath, name));
            return;
        }
        moveAllFilesUnder(sourceFileKey + "/", fileKey(targetFolderPath, name) + "/");
    }

    private void moveOneFile(String sourceKey, String targetKey) {
        if (objectExists(targetKey)) {
            throw new FileStorageException("옮길 곳에 같은 이름이 이미 있습니다: " + targetKey);
        }
        moveObject(sourceKey, targetKey);
        log.info("S3 옮기기: {} → {}", sourceKey, targetKey);
    }

    private void moveAllFilesUnder(String sourcePrefix, String targetPrefix) {
        if (anyObjectUnder(targetPrefix)) {
            throw new FileStorageException("옮길 곳에 같은 이름의 폴더가 이미 있습니다: " + targetPrefix);
        }
        int movedCount = 0;
        try {
            // listObjectsV2Paginator: 다음 1,000개는 앞의 1,000개를 다 쓴 뒤에 저장소에 물어봅니다.
            for (ListObjectsV2Response page : s3Client.listObjectsV2Paginator(builder -> builder
                    .bucket(properties.bucket())
                    .prefix(sourcePrefix))) {
                for (S3Object object : page.contents()) {
                    String targetKey = targetPrefix + object.key().substring(sourcePrefix.length());
                    moveObject(object.key(), targetKey);
                    movedCount++;
                }
            }
        } catch (SdkException e) {
            throw storageError("폴더를 옮기다 멈췄습니다 (" + movedCount + "개 옮김): " + sourcePrefix, e);
        }
        log.info("S3 폴더 옮기기: {} → {} ({}개)", sourcePrefix, targetPrefix, movedCount);
    }

    // ═════════════════════════ 도우미 ═════════════════════════

    /** 폴더 경로 + 파일 이름 → 저장소 키.  ("/", "a.zip") → files/a.zip,  ("/배포", "a.zip") → files/배포/a.zip */
    private static String fileKey(String folderPath, String fileName) {
        if ("/".equals(folderPath)) {
            return FILES_PREFIX + fileName;
        }
        return FILES_PREFIX + folderPath.substring(1) + "/" + fileName;
    }

    private static String incomingKey(String uploadId) {
        return INCOMING_PREFIX + uploadId;
    }

    /** 복사한 뒤 원래 것을 지웁니다. (저장소 안에서 복사. 한 번에 5GB 까지) */
    private void moveObject(String sourceKey, String targetKey) {
        try {
            s3Client.copyObject(builder -> builder
                    .sourceBucket(properties.bucket()).sourceKey(sourceKey)
                    .destinationBucket(properties.bucket()).destinationKey(targetKey));
        } catch (SdkException e) {
            throw storageError("파일을 옮기지 못했습니다: " + sourceKey + " → " + targetKey, e);
        }
        deleteObject(sourceKey);
    }

    /** 지웁니다. S3 는 없는 것을 지워도 성공으로 답합니다. */
    private void deleteObject(String key) {
        try {
            s3Client.deleteObject(builder -> builder.bucket(properties.bucket()).key(key));
        } catch (SdkException e) {
            throw storageError("파일을 지우지 못했습니다: " + key, e);
        }
    }

    private boolean objectExists(String key) {
        try {
            s3Client.headObject(builder -> builder.bucket(properties.bucket()).key(key));
            return true;
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return false;
            }
            throw storageError("파일이 있는지 확인하지 못했습니다: " + key, e);
        } catch (SdkException e) {
            throw storageError("파일이 있는지 확인하지 못했습니다: " + key, e);
        }
    }

    /** 이 앞머리로 시작하는 것이 하나라도 있나 (1개만 물어봄) */
    private boolean anyObjectUnder(String prefix) {
        try {
            ListObjectsV2Response response = s3Client.listObjectsV2(builder -> builder
                    .bucket(properties.bucket()).prefix(prefix).maxKeys(1));
            return !response.contents().isEmpty();
        } catch (SdkException e) {
            throw storageError("폴더가 있는지 확인하지 못했습니다: " + prefix, e);
        }
    }

    private static FileStorageException storageError(String message, SdkException e) {
        log.warn("S3 저장소 오류: {} - {}", message, e.getMessage());
        return new FileStorageException("파일 저장소(S3): " + message, e);
    }
}
