package com.ftpupdater.api.file.application.port.out;

import java.util.List;

/**
 * [출력 포트] 폴더마다 적어 둔 파일 수가 맞는지 보고 고치기.
 * 파일을 넣고 뺄 때 수를 바꾸는 일은 여기가 아니라 SaveStoredFilePort 가 파일과 함께 합니다.
 */
public interface FileCountPort {

    /** 경로순으로 afterPath 다음 폴더 size 개를 실제로 세어 봅니다. (처음이면 "") */
    List<FileCountCheck> compareFileCounts(String afterPath, int size);

    /** 이 폴더의 파일을 다시 세어 적습니다. 세는 동안 이 폴더에 올리기·삭제는 잠깐 기다립니다. */
    void recountFiles(String folderPath);

    record FileCountCheck(String folderPath, long savedCount, long realCount) {

        public boolean isWrong() {
            return savedCount != realCount;
        }
    }
}
