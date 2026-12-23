package com.ftpupdater.api.file.application.port.in;

import com.ftpupdater.api.common.request.Requester;

/**
 * [입력 포트] 파일이나 폴더를 다른 폴더로 옮기기. 저장소와 파일 목록(DB)에서 옮기고, 기록을 남깁니다.
 *
 * 기록은 옮긴 파일마다 한 줄씩 남깁니다. 한 번에 옮긴 파일들은 같은 작업 번호(moveId)를 가집니다.
 * 옮길 곳에 같은 이름이 있으면 덮어쓰지 않고 MoveTargetExistsException 을 던집니다.
 */
public interface MoveUseCase {

    /**
     * 파일 하나를 targetFolderPath 로 옮깁니다.
     *
     * @throws StoredFileNotFoundException 옮길 파일이 목록에 없을 때
     * @throws MoveTargetExistsException   옮길 곳에 같은 이름의 파일이 있을 때
     * @throws InvalidMoveException        이미 그 폴더에 있을 때
     */
    MoveResult moveFile(Requester requester, String folderPath, String fileName, String targetFolderPath);

    /**
     * 폴더를 통째로(하위 폴더와 파일까지) targetFolderPath 안으로 옮깁니다.
     * 예) "/a/사진" 을 "/b" 로 → "/b/사진"
     *
     * @throws StoredFolderNotFoundException 옮길 폴더가 목록에 없을 때
     * @throws MoveTargetExistsException     옮길 곳에 같은 이름의 폴더가 있을 때
     * @throws InvalidMoveException          맨 위 폴더, 이미 그 폴더에 있음, 자기 안으로 옮기려 함
     */
    MoveResult moveFolder(Requester requester, String folderPath, String targetFolderPath);
}
