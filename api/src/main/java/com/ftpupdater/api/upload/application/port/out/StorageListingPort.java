package com.ftpupdater.api.upload.application.port.out;

import java.util.List;
import java.util.Set;

/**
 * [출력 포트] 저장소를 훑어보기 (저장소 점검: 초기 가져오기, 대사). 지금은 S3 만 (adapter/out/s3).
 * 저장소가 SFTP 이면 이 포트를 구현한 것이 없습니다.
 *
 * 저장소가 아주 커도(1억 개) 되게, 언제나 정해진 개수씩 나눠서 봅니다. 한 번에 다 읽지 않습니다.
 * 모든 메서드는 실패하면 FileStorageException 을 던집니다.
 */
public interface StorageListingPort {

    /**
     * 저장소의 파일을 이름순으로 size 개씩.
     *
     * @param folderPath    null 이면 저장소 전체(하위 폴더 안까지 모두).
     *                      있으면 그 폴더 바로 안의 파일과 하위 폴더 이름만 (하위 폴더 안은 보지 않음)
     * @param afterPosition 지난번 결과의 lastPosition. 처음이면 null.
     *                      (어떤 모양인지는 저장소 어댑터가 정함. 작업 표에 저장해 두었다가 그대로 다시 넘김)
     */
    StorageListingPage listFiles(String folderPath, String afterPosition, int size);

    /**
     * names(폴더 folderPath 바로 안의 파일 이름들, 이름순) 중에서 저장소에 정말 있는 것만 돌려줍니다.
     * afterName 다음부터 names 의 마지막 이름까지만 저장소에 물어봅니다. (afterName 이 null 이면 폴더 처음부터)
     *
     * 이름순은 "UTF-8 바이트 순"입니다. 목록 DB 도 같은 순서여야 합니다. (DB 정렬 규칙 C)
     */
    Set<String> keepExisting(String folderPath, String afterName, List<String> names);
}
