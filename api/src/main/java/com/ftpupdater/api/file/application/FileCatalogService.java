package com.ftpupdater.api.file.application;

import com.ftpupdater.api.file.FileCatalog;
import com.ftpupdater.api.file.FileCatalogForScan;
import com.ftpupdater.api.file.StoredFile;
import com.ftpupdater.api.file.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.file.application.port.out.SaveStoredFilePort;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * [유스케이스 구현] 다른 모듈에 파일 목록(DB)을 열어 주는 창구. (FileCatalog, FileCatalogForScan)
 * 하는 일은 출력 포트에 그대로 넘기는 것뿐입니다. 공개해도 되는 기능만 골라서 여는 것이 목적입니다.
 */
@Service
class FileCatalogService implements FileCatalog, FileCatalogForScan {

    private final LoadStoredFilePort loadPort;
    private final SaveStoredFilePort savePort;

    FileCatalogService(LoadStoredFilePort loadPort, SaveStoredFilePort savePort) {
        this.loadPort = loadPort;
        this.savePort = savePort;
    }

    // ───────── 올리기·내려받기용 (FileCatalog) ─────────

    @Override
    public Optional<StoredFile> findFile(String folderPath, String fileName) {
        return loadPort.findFile(folderPath, fileName);
    }

    @Override
    public void saveFile(StoredFile file) {
        savePort.saveFile(file);
    }

    // ───────── 저장소 점검용 (FileCatalogForScan) ─────────

    @Override
    public List<StoredFile> findFiles(String folderPath, String afterName, int size) {
        return loadPort.findFiles(folderPath, afterName, size);
    }

    @Override
    public Map<String, StoredFile> findFilesNamed(String folderPath, Collection<String> names) {
        return loadPort.findFilesNamed(folderPath, names);
    }

    @Override
    public Optional<String> findNextFolderPath(String afterPath) {
        return loadPort.findNextFolderPath(afterPath);
    }

    @Override
    public boolean sortsNamesByByteOrder() {
        return loadPort.sortsNamesByByteOrder();
    }

    @Override
    public int addFilesIfAbsent(List<StoredFile> files) {
        return savePort.addFilesIfAbsent(files);
    }

    @Override
    public void addFoldersIfAbsent(List<String> folderPaths) {
        savePort.addFoldersIfAbsent(folderPaths);
    }
}
