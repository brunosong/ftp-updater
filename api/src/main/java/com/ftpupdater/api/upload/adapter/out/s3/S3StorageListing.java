package com.ftpupdater.api.upload.adapter.out.s3;

import com.ftpupdater.api.upload.application.port.out.FileStorageException;
import com.ftpupdater.api.upload.application.port.out.StorageListingPage;
import com.ftpupdater.api.upload.application.port.out.StorageListingPort;
import com.ftpupdater.api.upload.domain.FolderPaths;
import com.ftpupdater.api.upload.domain.StorageEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * [출력 어댑터] S3 저장소 훑어보기 (저장소 점검: 초기 가져오기, 대사). app.storage.type 이 s3 일 때만.
 *
 * S3 의 목록 보기(ListObjectsV2)는
 *   - 언제나 키(이름)의 UTF-8 바이트 순으로 줍니다. 한 번에 1,000개까지.
 *   - startAfter 를 주면 그 키 "다음"부터 줍니다. → 어디까지 봤는지를 키 하나로 저장해 두면 이어서 볼 수 있음
 *   - delimiter "/" 를 주면 하위 폴더 안의 것은 빼고 그 폴더 바로 안의 파일만 줍니다.
 *
 * 진짜 자리(files/)만 봅니다. 받는 자리(incoming/)의 올리는 중인 파일은 보지 않습니다.
 */
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "s3")
class S3StorageListing implements StorageListingPort {

    private static final Logger log = LoggerFactory.getLogger(S3StorageListing.class);

    private static final String FILES_PREFIX = "files/";   // S3FileStorage 와 같은 자리

    private final S3Properties properties;
    private final S3Client s3Client;

    S3StorageListing(S3Properties properties, S3Client s3Client) {
        this.properties = properties;
        this.s3Client = s3Client;
    }

    // ═════════════════════════ 전체를 이름순으로 ═════════════════════════

    /** afterPosition 은 지난번에 마지막으로 본 키 (예: files/배포/a.zip) */
    @Override
    public StorageListingPage listFiles(String afterPosition, int size) {
        ListObjectsV2Request.Builder request = ListObjectsV2Request.builder()
                .bucket(properties.bucket())
                .prefix(FILES_PREFIX)
                .maxKeys(size);
        if (afterPosition != null) {
            request.startAfter(afterPosition);
        }

        ListObjectsV2Response response = list(request.build());

        List<StorageEntry> entries = new ArrayList<>();
        String lastKey = null;
        for (S3Object object : response.contents()) {
            lastKey = object.key();
            if (object.key().endsWith("/")) {
                continue; // 빈 폴더 표시 (사이버덕 같은 도구가 폴더를 만들 때 남기는 0바이트 키). 파일이 아님
            }
            entries.add(toEntry(object));
        }
        return new StorageListingPage(entries, lastKey, Boolean.TRUE.equals(response.isTruncated()));
    }

    /** 키 → 폴더 + 파일 이름.  files/배포/2026/a.zip → ("/배포/2026", "a.zip"),  files/a.zip → ("/", "a.zip") */
    private static StorageEntry toEntry(S3Object object) {
        String relativeKey = object.key().substring(FILES_PREFIX.length());
        int lastSlash = relativeKey.lastIndexOf('/');

        String folderPath;
        String fileName;
        if (lastSlash < 0) {
            folderPath = FolderPaths.ROOT;
            fileName = relativeKey;
        } else {
            // 맨 앞이 "/" 인 키(files//a.zip)는 "//" 가 남아서 이름 검사에서 걸러집니다.
            folderPath = "/" + relativeKey.substring(0, lastSlash);
            fileName = relativeKey.substring(lastSlash + 1);
        }
        return new StorageEntry(folderPath, fileName, relativeKey, object.size(), object.lastModified());
    }

    // ═════════════════════════ 폴더 하나에서 이름들이 있나 ═════════════════════════

    /**
     * 폴더 바로 안의 파일을 afterName 다음부터 이름순으로 받으며, names 의 마지막 이름을 지나면 멈춥니다.
     * 파일마다 하나씩 묻지 않고(1,000번) 목록으로 한두 번에 확인합니다.
     */
    @Override
    public Set<String> keepExisting(String folderPath, String afterName, List<String> names) {
        Set<String> existing = new HashSet<>();
        if (names.isEmpty()) {
            return existing;
        }
        Set<String> wanted = new HashSet<>(names);
        String lastName = names.get(names.size() - 1);
        String prefix = folderPrefix(folderPath);

        String startAfter = afterName == null ? null : prefix + afterName;
        while (true) {
            ListObjectsV2Response response = list(folderRequest(prefix, startAfter, names.size()));
            for (S3Object object : response.contents()) {
                String name = object.key().substring(prefix.length());
                if (wanted.contains(name)) {
                    existing.add(name);
                }
                if (compareBytes(name, lastName) >= 0) {
                    return existing; // names 의 마지막 이름까지 봤음
                }
            }
            if (!Boolean.TRUE.equals(response.isTruncated()) || response.contents().isEmpty()) {
                return existing;
            }
            startAfter = response.contents().get(response.contents().size() - 1).key();
        }
    }

    private ListObjectsV2Request folderRequest(String prefix, String startAfter, int size) {
        ListObjectsV2Request.Builder request = ListObjectsV2Request.builder()
                .bucket(properties.bucket())
                .prefix(prefix)
                .delimiter("/")      // 하위 폴더 안의 파일은 빼고
                .maxKeys(Math.max(size, 1));
        if (startAfter != null) {
            request.startAfter(startAfter);
        }
        return request.build();
    }

    /** 폴더 → 키 앞머리.  "/" → files/,  "/배포" → files/배포/ */
    private static String folderPrefix(String folderPath) {
        if (FolderPaths.ROOT.equals(folderPath)) {
            return FILES_PREFIX;
        }
        return FILES_PREFIX + folderPath.substring(1) + "/";
    }

    /**
     * 이름 두 개를 S3 와 같은 순서(UTF-8 바이트 순)로 비교합니다.
     * 자바의 String.compareTo 는 UTF-16 순이라 일부 글자(이모지 등)에서 순서가 달라서 쓰지 않습니다.
     */
    private static int compareBytes(String left, String right) {
        return Arrays.compareUnsigned(left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
    }

    private ListObjectsV2Response list(ListObjectsV2Request request) {
        try {
            return s3Client.listObjectsV2(request);
        } catch (SdkException e) {
            log.warn("S3 저장소 오류: 목록을 받지 못했습니다 ({}) - {}", request.prefix(), e.getMessage());
            throw new FileStorageException("파일 저장소(S3): 목록을 받지 못했습니다: " + request.prefix(), e);
        }
    }
}
