package com.ftpupdater.api.file.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * DB 테이블(stored_folder)과 1:1로 맞춘 클래스. 저장소의 폴더 목록입니다. (맨 위 "/" 는 넣지 않음)
 *
 * 파일 목록만으로도 폴더를 알 수 있지만, 파일이 천만 건이면 "하위 폴더 목록"을 뽑기가 느려서 따로 둡니다.
 * (상위 폴더, 이름) 인덱스로 "이 폴더 바로 아래 폴더들"을 이름순으로 빠르게 찾습니다.
 *
 * 표에는 있지만 여기에 일부러 넣지 않은 칸:
 *   file_count : 폴더 안 파일 수. 여기에 넣으면 폴더를 옮길 때 JPA 가 읽어 둔 예전 값을 다시 써서,
 *                그사이 다른 사람이 올린 수가 사라질 수 있습니다. 그래서 SQL 로 더하고 빼기만 합니다. (StoredFolderJpaRepository)
 *   name       : 폴더 이름. DB 가 path 에서 저절로 만듭니다.
 */
@Entity
@Table(name = "stored_folder")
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

    /** 폴더를 옮겨서 경로가 바뀝니다. */
    void moveTo(String newPath, String newParentPath) {
        this.path = newPath;
        this.parentPath = newParentPath;
    }

    String getPath() { return path; }
    String getParentPath() { return parentPath; }
}
