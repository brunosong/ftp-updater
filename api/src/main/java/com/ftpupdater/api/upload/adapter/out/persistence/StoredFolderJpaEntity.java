package com.ftpupdater.api.upload.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * DB 테이블(stored_folder)과 1:1로 맞춘 클래스. 저장소의 폴더 목록입니다. (맨 위 "/" 는 넣지 않음)
 *
 * 파일 목록만으로도 폴더를 알 수 있지만, 파일이 천만 건이면 "하위 폴더 목록"을 뽑기가 느려서 따로 둡니다.
 * 상위 폴더(parentPath) 인덱스로 "이 폴더 바로 아래 폴더들"을 빠르게 찾습니다.
 */
@Entity
@Table(name = "stored_folder", indexes = {
        @Index(name = "idx_stored_folder_parent", columnList = "parentPath")
})
class StoredFolderJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 예: /images/banner */
    @Column(nullable = false, unique = true, length = 500)
    private String path;

    /** 예: /images (맨 위 폴더면 /) */
    @Column(nullable = false, length = 500)
    private String parentPath;

    protected StoredFolderJpaEntity() {
        // JPA용 기본 생성자
    }

    StoredFolderJpaEntity(String path, String parentPath) {
        this.path = path;
        this.parentPath = parentPath;
    }

    /** 폴더를 옮겨서 경로가 바뀝니다. */
    void moveTo(String newPath, String newParentPath) {
        this.path = newPath;
        this.parentPath = newParentPath;
    }

    String getPath() { return path; }
    String getParentPath() { return parentPath; }
}
