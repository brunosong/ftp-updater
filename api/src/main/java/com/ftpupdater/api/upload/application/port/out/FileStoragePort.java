package com.ftpupdater.api.upload.application.port.out;

import java.io.InputStream;
import java.io.OutputStream;
import java.time.Instant;
import java.util.Optional;

/**
 * [출력 포트] 파일 저장소. 설정(app.storage.type)에 따라 구현이 바뀝니다.
 *   - s3   : 오브젝트 스토리지 (adapter/out/s3). 클라이언트가 임시 업로드 주소로 직접 올림. 운영용
 *   - sftp : SFTP 서버, 예: NAS (adapter/out/sftp). 클라이언트 → API 서버 → SFTP
 */
public interface FileStoragePort {

    /**
     * 업로드를 시작할 때: 클라이언트가 파일을 어디로 보내야 하는지 정합니다.
     * S3 는 "이 해시의 파일만 받는" 임시 업로드 주소를 만들어 줍니다.
     */
    UploadTarget prepareUpload(String folderPath, String fileName, String sha256Hex);

    /**
     * API 서버를 거쳐 받는 저장소(SFTP)만: content 를 저장합니다. 폴더가 없으면 만듭니다.
     *
     * 안전하게 저장하는 순서:
     *   1) 먼저 "임시 이름"으로 끝까지 받습니다.
     *   2) checkBeforeReplace 를 실행합니다. (예외를 던지면 임시 파일을 지우고 그 예외를 그대로 던짐)
     *   3) 통과하면 진짜 이름으로 바꿉니다. 같은 이름 파일이 있으면 교체합니다.
     *
     * @return 저장소에 적힌 저장된 파일의 수정 시각
     * @throws FileStorageException 저장 실패, 또는 직접 올리는 저장소(S3)에 호출했을 때
     */
    Instant store(String folderPath, String fileName, InputStream content, Runnable checkBeforeReplace);

    /**
     * 내려받을 때: 클라이언트가 파일을 어디서 받아야 하는지 정합니다.
     * S3 는 "이 파일 하나만, 몇 분 동안만" 받을 수 있는 임시 내려받기 주소를 만들어 줍니다.
     */
    DownloadTarget prepareDownload(String folderPath, String fileName);

    /**
     * API 서버를 거쳐 받는 저장소(SFTP)만: 파일 내용을 읽어서 out 으로 흘려보냅니다. (메모리에 다 올리지 않음)
     *
     * @throws FileStorageException 읽기 실패, 또는 직접 받는 저장소(S3)에 호출했을 때
     */
    void readFile(String folderPath, String fileName, OutputStream out);

    /**
     * 파일을 지웁니다. 이미 없으면 아무 일도 하지 않습니다.
     *
     * @throws FileStorageException 지우지 못했을 때
     */
    void deleteFile(String folderPath, String fileName);

    /** 저장소에 있는 파일 하나의 정보. 없으면 빈 값. */
    Optional<StorageFileInfo> findFile(String folderPath, String fileName);

    /**
     * 저장소의 모든 폴더를 위에서부터 하나씩 읽으면서, 폴더마다 visitor 를 부릅니다.
     * 숨김 파일(.으로 시작), 시놀로지 NAS 시스템 폴더(@eaDir, #recycle 등)는 건너뜁니다.
     *
     * @throws FileStorageException 저장소 접속, 읽기 등이 실패했을 때
     */
    void visitAllFolders(StorageFolderVisitor visitor);
}
