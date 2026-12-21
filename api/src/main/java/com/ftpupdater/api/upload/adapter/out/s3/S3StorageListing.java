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
import software.amazon.awssdk.services.s3.model.CommonPrefix;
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
 *   - delimiter "/" 를 주면 하위 폴더 안의 것은 하위 폴더 이름 하나(CommonPrefix, 예: files/배포/2026/)로 묶어 줍니다.
 *     파일과 하위 폴더 이름이 섞여서 이름순으로 오고, 둘 다 1,000개 안에 셉니다.
 *
 * 진짜 자리(files/)만 봅니다. 받는 자리(incoming/)의 올리는 중인 파일은 보지 않습니다.
 */
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "s3")
class S3StorageListing implements StorageListingPort {

    private static final Logger log = LoggerFactory.getLogger(S3StorageListing.class);

    private static final String FILES_PREFIX = "files/";   // S3FileStorage 와 같은 자리

    /**
     * 하위 폴더 이름(예: files/배포/2026/) 다음부터 보려고 뒤에 붙이는 가장 큰 글자 (U+10FFFF).
     * startAfter 에 "files/배포/2026/" 를 그대로 주면 그 안의 키(files/배포/2026/a.zip)가 더 뒤라서
     * 같은 하위 폴더 이름이 또 옵니다. 이 글자를 붙이면 그 하위 폴더 안을 모두 건너뜁니다.
     */
    private static final String AFTER_EVERYTHING = new String(Character.toChars(Character.MAX_CODE_POINT));

    private final S3Properties properties;
    private final S3Client s3Client;

    S3StorageListing(S3Properties properties, S3Client s3Client) {
        this.properties = properties;
        this.s3Client = s3Client;
    }

    // ═════════════════════════ 이름순으로 훑기 ═════════════════════════

    /** afterPosition 은 지난번에 마지막으로 본 자리 (예: files/배포/a.zip) */
    @Override
    public StorageListingPage listFiles(String folderPath, String afterPosition, int size) {
        if (folderPath == null) {
            return listWholeStorage(afterPosition, size);
        }
        return listOneFolder(folderPath, afterPosition, size);
    }

    /** 저장소 전체: 하위 폴더 안까지 모든 키를 한 줄로 */
    private StorageListingPage listWholeStorage(String afterPosition, int size) {
        ListObjectsV2Response response = list(request(FILES_PREFIX, null, afterPosition, size));

        List<StorageEntry> entries = new ArrayList<>();
        String lastPosition = null;
        for (S3Object object : response.contents()) {
            lastPosition = object.key();
            if (object.key().endsWith("/")) {
                continue; // 빈 폴더 표시 (사이버덕 같은 도구가 폴더를 만들 때 남기는 0바이트 키). 파일이 아님
            }
            entries.add(toEntry(object));
        }
        return new StorageListingPage(entries, List.of(), lastPosition, isTruncated(response));
    }

    /** 폴더 하나: 바로 안의 파일과 하위 폴더 이름만 */
    private StorageListingPage listOneFolder(String folderPath, String afterPosition, int size) {
        String prefix = folderPrefix(folderPath);
        ListObjectsV2Response response = list(request(prefix, "/", afterPosition, size));

        List<StorageEntry> entries = new ArrayList<>();
        String lastPosition = null;
        for (S3Object object : response.contents()) {
            lastPosition = laterOf(lastPosition, object.key());
            if (object.key().equals(prefix)) {
                continue; // 이 폴더 자신의 빈 폴더 표시
            }
            entries.add(toEntry(object));
        }

        List<String> childFolderPaths = new ArrayList<>();
        for (CommonPrefix childPrefix : response.commonPrefixes()) {
            lastPosition = laterOf(lastPosition, childPrefix.prefix() + AFTER_EVERYTHING);
            childFolderPaths.add(toFolderPath(childPrefix.prefix()));
        }
        return new StorageListingPage(entries, childFolderPaths, lastPosition, isTruncated(response));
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

    /** 하위 폴더 이름 → 폴더 경로.  files/배포/2026/ → /배포/2026 */
    private static String toFolderPath(String childPrefix) {
        String relative = childPrefix.substring(FILES_PREFIX.length(), childPrefix.length() - 1);
        return "/" + relative;
    }

    // ═════════════════════════ 폴더 하나에서 이름들이 있나 ═════════════════════════

    /**
     * 폴더 바로 안의 파일을 afterName 다음부터 이름순으로 받으며, names 의 마지막 이름을 지나면 멈춥니다.
     * 파일마다 하나씩 묻지 않고(1,000번) 목록으로 한두 번에 확인합니다.
     *
     * 다음 쪽은 SDK 의 paginator 가 이어 받기 표(continuation token)로 가져옵니다.
     * (한 쪽이 하위 폴더 이름으로만 꽉 차서 파일이 0개여도 끝이 아니므로, "isTruncated" 만 보고 이어서 받음)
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

        try {
            for (ListObjectsV2Response page : s3Client.listObjectsV2Paginator(request(prefix, "/", startAfter, names.size()))) {
                for (S3Object object : page.contents()) {
                    String name = object.key().substring(prefix.length());
                    if (wanted.contains(name)) {
                        existing.add(name);
                    }
                    if (compareBytes(name, lastName) >= 0) {
                        return existing; // names 의 마지막 이름까지 봤음
                    }
                }
            }
        } catch (SdkException e) {
            throw storageError(prefix, e);
        }
        return existing;
    }

    // ═════════════════════════ 도우미 ═════════════════════════

    private ListObjectsV2Request request(String prefix, String delimiter, String startAfter, int size) {
        ListObjectsV2Request.Builder request = ListObjectsV2Request.builder()
                .bucket(properties.bucket())
                .prefix(prefix)
                .maxKeys(Math.max(size, 1));
        if (delimiter != null) {
            request.delimiter(delimiter);
        }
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

    /** 둘 중 S3 순서로 더 뒤인 것 (처음이면 null 이 옴) */
    private static String laterOf(String current, String candidate) {
        if (current == null || compareBytes(candidate, current) > 0) {
            return candidate;
        }
        return current;
    }

    /**
     * 이름 두 개를 S3 와 같은 순서(UTF-8 바이트 순)로 비교합니다.
     * 자바의 String.compareTo 는 UTF-16 순이라 일부 글자(이모지 등)에서 순서가 달라서 쓰지 않습니다.
     */
    private static int compareBytes(String left, String right) {
        return Arrays.compareUnsigned(left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
    }

    private static boolean isTruncated(ListObjectsV2Response response) {
        return Boolean.TRUE.equals(response.isTruncated());
    }

    private ListObjectsV2Response list(ListObjectsV2Request request) {
        try {
            return s3Client.listObjectsV2(request);
        } catch (SdkException e) {
            throw storageError(request.prefix(), e);
        }
    }

    private static FileStorageException storageError(String prefix, SdkException e) {
        log.warn("S3 저장소 오류: 목록을 받지 못했습니다 ({}) - {}", prefix, e.getMessage());
        return new FileStorageException("파일 저장소(S3): 목록을 받지 못했습니다: " + prefix, e);
    }
}
