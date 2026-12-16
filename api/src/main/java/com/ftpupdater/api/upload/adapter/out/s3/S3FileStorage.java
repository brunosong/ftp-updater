package com.ftpupdater.api.upload.adapter.out.s3;

import com.ftpupdater.api.upload.application.port.out.DownloadTarget;
import com.ftpupdater.api.upload.application.port.out.FileStorageException;
import com.ftpupdater.api.upload.application.port.out.FileStoragePort;
import com.ftpupdater.api.upload.application.port.out.StorageFileInfo;
import com.ftpupdater.api.upload.application.port.out.StorageFolderVisitor;
import com.ftpupdater.api.upload.application.port.out.UploadTarget;
import com.ftpupdater.api.upload.domain.FolderPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.ChecksumMode;
import software.amazon.awssdk.services.s3.model.CommonPrefix;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.S3Object;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * [출력 어댑터] 파일 저장소 포트(FileStoragePort)를 S3 방식 오브젝트 스토리지로 구현합니다. (AWS SDK 사용)
 * 설정 app.storage.type 이 s3 일 때 씁니다. 운영용입니다.
 *
 * 업로드 방식 (Presigned URL):
 *   1) 업로드 시작 때 서버가 "이 파일 하나만, 이 해시의 내용만, 몇 분 동안만" 올릴 수 있는 임시 주소를 만듭니다.
 *   2) 클라이언트가 그 주소로 저장소에 직접 올립니다. → 파일이 API 서버를 거치지 않아서 서버 부담이 없습니다.
 *   3) 저장소는 받은 내용의 해시가 주소에 적힌 해시와 다르면 거부합니다. (기존 파일은 그대로)
 *   4) 클라이언트가 "다 올렸어요" 하면 서버가 findFile() 로 저장소에서 파일을 다시 확인합니다.
 *
 * 내려받기도 같은 방식입니다. 서버가 "이 파일 하나만, 몇 분 동안만" 받을 수 있는 임시 주소를 만들어 줍니다.
 *
 * 저장소 열쇠는 서버만 가지고, 클라이언트는 임시 주소만 받습니다.
 *
 * 경로 → 저장소 이름(키): 폴더 /images/banner 의 logo.png → [basePrefix/]images/banner/logo.png
 */
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "s3")
class S3FileStorage implements FileStoragePort, DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(S3FileStorage.class);

    private final S3Properties properties;
    private final S3Client s3;
    private final S3Presigner presigner;

    S3FileStorage(S3Properties properties) {
        checkConfigured(properties);
        this.properties = properties;

        StaticCredentialsProvider credentials = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(properties.accessKey(), properties.secretKey()));
        Region region = Region.of(properties.region());

        S3ClientBuilder clientBuilder = S3Client.builder()
                .region(region)
                .credentialsProvider(credentials)
                .forcePathStyle(properties.pathStyle())
                // S3 와 똑같지 않은 저장소(MinIO, 네이버 등)와도 잘 맞도록, 꼭 필요할 때만 체크섬을 계산합니다.
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED);
        S3Presigner.Builder presignerBuilder = S3Presigner.builder()
                .region(region)
                .credentialsProvider(credentials)
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(properties.pathStyle()).build());

        if (!isBlank(properties.endpoint())) {
            clientBuilder.endpointOverride(URI.create(properties.endpoint()));
            presignerBuilder.endpointOverride(URI.create(properties.endpoint()));
        }
        this.s3 = clientBuilder.build();
        this.presigner = presignerBuilder.build();
        log.info("파일 저장소: S3 방식 (버킷 {}, 주소 {})", properties.bucket(), properties.endpoint());
    }

    /** 꼭 필요한 설정이 비어 있으면 서버가 시작할 때 바로 알려줍니다. */
    private static void checkConfigured(S3Properties properties) {
        if (isBlank(properties.bucket()) || isBlank(properties.region())) {
            throw new IllegalStateException("S3 설정이 없습니다. (app.s3.bucket, app.s3.region)");
        }
        if (isBlank(properties.accessKey()) || isBlank(properties.secretKey())) {
            throw new IllegalStateException("S3 열쇠 설정이 없습니다. (app.s3.access-key, app.s3.secret-key)");
        }
    }

    @Override
    public void destroy() {
        presigner.close();
        s3.close();
    }

    // ───────── 업로드 ─────────

    /**
     * 임시 업로드 주소를 만듭니다. 주소에는 서명이 들어 있어서 다음을 바꾸면 저장소가 거부합니다.
     *   - 파일 위치(키), 유효 시간
     *   - 파일 종류(Content-Type): CDN 이 이미지를 이미지로 보내도록 서버가 확장자로 정함
     *   - 파일 해시(x-amz-checksum-sha256): 저장소가 받은 내용의 해시와 비교함
     */
    @Override
    public UploadTarget prepareUpload(String folderPath, String fileName, String sha256Hex) {
        String hashBase64 = Base64.getEncoder().encodeToString(HexFormat.of().parseHex(sha256Hex));
        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(properties.bucket())
                .key(objectKey(folderPath, fileName))
                .contentType(contentTypeOf(fileName))
                .checksumSHA256(hashBase64)
                .build();
        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(properties.uploadUrlExpiry())
                .putObjectRequest(putRequest)
                .build();

        PresignedPutObjectRequest presigned = presigner.presignPutObject(presignRequest);
        return UploadTarget.direct(presigned.url().toString(), headersForClient(presigned.signedHeaders()));
    }

    /** 서명에 들어간 머리글 중 클라이언트가 붙여야 하는 것만. (host 는 주소에 이미 들어 있어서 뺌) */
    private static Map<String, String> headersForClient(Map<String, List<String>> signedHeaders) {
        Map<String, String> headers = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> header : signedHeaders.entrySet()) {
            if (header.getKey().equalsIgnoreCase("host")) {
                continue;
            }
            headers.put(header.getKey(), String.join(",", header.getValue()));
        }
        return headers;
    }

    private static String contentTypeOf(String fileName) {
        return MediaTypeFactory.getMediaType(fileName).orElse(MediaType.APPLICATION_OCTET_STREAM).toString();
    }

    /** S3 는 클라이언트가 직접 올리므로 서버가 파일을 받는 일은 없습니다. */
    @Override
    public Instant store(String folderPath, String fileName, InputStream content, Runnable checkBeforeReplace) {
        throw new FileStorageException("이 저장소(S3)는 서버를 거쳐 올리지 않습니다. 업로드 시작 때 받은 주소로 직접 올리세요.");
    }

    // ───────── 내려받기, 지우기 ─────────

    /** 임시 내려받기 주소를 만듭니다. 유효 시간은 업로드 주소와 같습니다. (app.s3.upload-url-expiry) */
    @Override
    public DownloadTarget prepareDownload(String folderPath, String fileName) {
        GetObjectRequest getRequest = GetObjectRequest.builder()
                .bucket(properties.bucket())
                .key(objectKey(folderPath, fileName))
                .build();
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(properties.uploadUrlExpiry())
                .getObjectRequest(getRequest)
                .build();

        PresignedGetObjectRequest presigned = presigner.presignGetObject(presignRequest);
        return DownloadTarget.direct(presigned.url().toString());
    }

    /** S3 는 클라이언트가 직접 받으므로 서버가 파일을 보내는 일은 없습니다. */
    @Override
    public void readFile(String folderPath, String fileName, OutputStream out) {
        throw new FileStorageException("이 저장소(S3)는 서버를 거쳐 받지 않습니다. 내려받기 준비 때 받은 주소에서 직접 받으세요.");
    }

    /** S3 는 없는 파일을 지워도 오류를 내지 않습니다. */
    @Override
    public void deleteFile(String folderPath, String fileName) {
        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucket(properties.bucket())
                .key(objectKey(folderPath, fileName))
                .build();
        try {
            s3.deleteObject(request);
            log.info("S3 삭제 완료: {}", request.key());
        } catch (SdkException e) {
            throw storageError("파일을 지우지 못했습니다", e);
        }
    }

    // ───────── 파일 확인 ─────────

    @Override
    public Optional<StorageFileInfo> findFile(String folderPath, String fileName) {
        HeadObjectRequest request = HeadObjectRequest.builder()
                .bucket(properties.bucket())
                .key(objectKey(folderPath, fileName))
                .checksumMode(ChecksumMode.ENABLED) // 올릴 때 보낸 해시도 함께 받기
                .build();
        try {
            HeadObjectResponse head = s3.headObject(request);
            return Optional.of(new StorageFileInfo(fileName, head.contentLength(), head.lastModified(),
                    toHex(head.checksumSHA256())));
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return Optional.empty();
            }
            throw storageError("파일을 확인하지 못했습니다", e);
        } catch (SdkException e) {
            throw storageError("파일을 확인하지 못했습니다", e);
        }
    }

    /** 저장소가 주는 해시(Base64)를 16진수로. 없거나 조각 업로드 해시(끝에 -숫자)면 null */
    private static String toHex(String checksumBase64) {
        if (checksumBase64 == null || checksumBase64.contains("-")) {
            return null;
        }
        return HexFormat.of().formatHex(Base64.getDecoder().decode(checksumBase64));
    }

    // ───────── 저장소 훑기 (동기화) ─────────

    /**
     * S3 에는 진짜 폴더가 없고 "images/banner/logo.png" 같은 이름만 있습니다.
     * 구분자 "/" 를 주고 목록을 달라고 하면, 폴더처럼 "바로 안의 파일"과 "하위 폴더 이름"을 나눠서 줍니다.
     * 맨 위 폴더부터 하위 폴더를 "읽을 목록"에 넣어 가며 모든 폴더를 한 번씩 읽습니다.
     */
    @Override
    public void visitAllFolders(StorageFolderVisitor visitor) {
        Deque<String> foldersToRead = new ArrayDeque<>();
        foldersToRead.add(FolderPaths.ROOT);
        try {
            while (!foldersToRead.isEmpty()) {
                String folderPath = foldersToRead.poll();
                List<StorageFileInfo> files = readFolder(folderPath, foldersToRead);
                visitor.visit(folderPath, files);
            }
        } catch (SdkException e) {
            throw storageError("저장소를 읽지 못했습니다", e);
        }
    }

    /** 폴더 하나를 읽어서 파일 목록을 돌려주고, 하위 폴더는 foldersToRead 에 넣습니다. (1,000개씩 나눠서 받음) */
    private List<StorageFileInfo> readFolder(String folderPath, Deque<String> foldersToRead) {
        String folderKeyPrefix = folderKeyPrefix(folderPath);
        ListObjectsV2Request request = ListObjectsV2Request.builder()
                .bucket(properties.bucket())
                .prefix(folderKeyPrefix)
                .delimiter("/")
                .build();

        List<StorageFileInfo> files = new ArrayList<>();
        for (ListObjectsV2Response page : s3.listObjectsV2Paginator(request)) {
            addFiles(page.contents(), folderKeyPrefix, files);
            addChildFolders(page.commonPrefixes(), folderKeyPrefix, folderPath, foldersToRead);
        }
        return files;
    }

    private static void addFiles(List<S3Object> objects, String folderKeyPrefix, List<StorageFileInfo> files) {
        for (S3Object object : objects) {
            String name = object.key().substring(folderKeyPrefix.length());
            if (name.isEmpty() || shouldSkip(name)) {
                continue; // 이름이 비었으면 "폴더 표시용" 빈 객체
            }
            files.add(new StorageFileInfo(name, object.size(), object.lastModified(), null));
        }
    }

    private static void addChildFolders(List<CommonPrefix> prefixes, String folderKeyPrefix, String folderPath,
                                        Deque<String> foldersToRead) {
        for (CommonPrefix prefix : prefixes) {
            // "images/banner/" → "banner"
            String childName = prefix.prefix().substring(folderKeyPrefix.length(), prefix.prefix().length() - 1);
            if (childName.isEmpty() || shouldSkip(childName)) {
                continue;
            }
            foldersToRead.add(FolderPaths.child(folderPath, childName));
        }
    }

    /** 숨김 파일(.), 시놀로지 시스템 폴더(@, #)는 목록에 넣지 않습니다. (SFTP 와 같은 규칙) */
    private static boolean shouldSkip(String name) {
        return name.startsWith(".") || name.startsWith("@") || name.startsWith("#");
    }

    // ───────── 경로 → 저장소 이름(키) ─────────

    /** 폴더 /images/banner, 파일 logo.png → [basePrefix/]images/banner/logo.png */
    private String objectKey(String folderPath, String fileName) {
        return folderKeyPrefix(folderPath) + fileName;
    }

    /** 폴더 / → [basePrefix/],  /images/banner → [basePrefix/]images/banner/ */
    private String folderKeyPrefix(String folderPath) {
        String base = basePrefix();
        if (FolderPaths.ROOT.equals(folderPath)) {
            return base;
        }
        return base + folderPath.substring(1) + "/";
    }

    /** 설정의 basePrefix 를 "cdn/" 모양으로 (앞뒤 / 정리). 비었으면 "" */
    private String basePrefix() {
        String base = properties.basePrefix();
        if (isBlank(base)) {
            return "";
        }
        String trimmed = base.strip();
        while (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1);
        }
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        if (trimmed.isEmpty()) {
            return "";
        }
        return trimmed + "/";
    }

    private static FileStorageException storageError(String what, Exception e) {
        log.warn("S3 오류 - {}: {}", what, e.getMessage());
        return new FileStorageException("파일 저장소(S3) 오류 - " + what + ": " + e.getMessage(), e);
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
