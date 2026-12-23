package com.ftpupdater.api.file.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

interface StoredFolderJpaRepository extends JpaRepository<StoredFolderJpaEntity, Long> {

    boolean existsByPath(String path);

    // ───────── 하위 폴더 목록 (이름순, 나눠서) ─────────
    //
    // afterName 은 지난 페이지의 마지막 이름입니다. 처음이면 "" (모든 이름이 "" 보다 뒤)
    // 폴더마다 읽는 것: 폴더 줄 하나 + "하위 폴더가 하나라도 있나". 파일이나 하위 폴더가 아무리 많아도 같습니다.
    //
    // "하위 폴더가 있나"를 exists 로 묻지 않는 이유: 한 폴더에 하위 폴더가 몰려 있으면 PostgreSQL 이 인덱스 대신
    // 표 전체를 훑는 쪽을 골라서 폴더 5만 개에 0.4초가 걸렸습니다. order by name limit 1 이면 (parent_path, name) 인덱스를 탑니다.

    /** parentPath 바로 아래 모든 폴더 */
    @NativeQuery("""
            select f.path as "path", f.file_count as "fileCount",
                   (select c.id from stored_folder c where c.parent_path = f.path order by c.name limit 1) is not null as "hasChildren"
            from stored_folder f
            where f.parent_path = :parentPath and f.name > :afterName
            order by f.name
            limit :size
            """)
    List<ChildFolderRow> findChildren(@Param("parentPath") String parentPath, @Param("afterName") String afterName,
                                      @Param("size") int size);

    /** parentPath 바로 아래 폴더 중 이름이 names 에 있는 것만 */
    @NativeQuery("""
            select f.path as "path", f.file_count as "fileCount",
                   (select c.id from stored_folder c where c.parent_path = f.path order by c.name limit 1) is not null as "hasChildren"
            from stored_folder f
            where f.parent_path = :parentPath and f.name in (:names) and f.name > :afterName
            order by f.name
            limit :size
            """)
    List<ChildFolderRow> findChildrenNamed(@Param("parentPath") String parentPath, @Param("names") Collection<String> names,
                                           @Param("afterName") String afterName, @Param("size") int size);

    /** 하위 폴더 목록의 한 줄 */
    interface ChildFolderRow {
        String getPath();

        long getFileCount();

        boolean getHasChildren();
    }

    // ───────── 파일 수 ─────────

    /**
     * 파일 수에 더합니다. (빼려면 음수) 읽고 나서 쓰지 않고 DB 안에서 한 번에 더하므로,
     * 여러 명이 동시에 올려도 하나도 빠지지 않습니다.
     */
    @Modifying
    @NativeQuery("update stored_folder set file_count = file_count + :change where path = :path")
    int addToFileCount(@Param("path") String path, @Param("change") long change);

    /** 경로순으로 afterPath 다음 폴더 size 개의 "적어 둔 파일 수"와 "실제로 센 파일 수" */
    @NativeQuery("""
            select f.path as "path", f.file_count as "savedCount",
                   (select count(*) from stored_file s where s.folder_path = f.path) as "realCount"
            from stored_folder f
            where f.path > :afterPath
            order by f.path
            limit :size
            """)
    List<FileCountRow> compareFileCounts(@Param("afterPath") String afterPath, @Param("size") int size);

    interface FileCountRow {
        String getPath();

        long getSavedCount();

        long getRealCount();
    }

    /** 폴더 줄을 잠급니다. 트랜잭션이 끝날 때까지 다른 요청은 이 폴더의 파일 수를 바꾸지 못하고 기다립니다. */
    @NativeQuery("select id from stored_folder where path = :path for update")
    Optional<Long> lockByPath(@Param("path") String path);

    @Modifying
    @NativeQuery("""
            update stored_folder set file_count = (select count(*) from stored_file where folder_path = :path)
            where path = :path
            """)
    void recountFiles(@Param("path") String path);

    // ───────── 폴더 옮기기 ─────────

    /** 폴더 자신과 그 아래 모든 폴더. children 은 "/a/사진/%" 같은 LIKE 패턴 */
    @Query("select f from StoredFolderJpaEntity f where f.path = :path or f.path like :children escape '\\'")
    List<StoredFolderJpaEntity> findSelfAndInside(@Param("path") String path, @Param("children") String children);

    // ───────── 저장소 점검용 ─────────

    /** 경로순으로 afterPath 다음 폴더 하나 (UNIQUE (path) 인덱스를 따라 한 칸만 읽음) */
    @NativeQuery("select path from stored_folder where path > :afterPath order by path limit 1")
    Optional<String> findNextPath(@Param("afterPath") String afterPath);

    /** 없을 때만 넣습니다. 넣었으면 1, 이미 있었으면 0 */
    @Modifying
    @NativeQuery("""
            insert into stored_folder (path, parent_path) values (:path, :parentPath)
            on conflict (path) do nothing
            """)
    int insertIfAbsent(@Param("path") String path, @Param("parentPath") String parentPath);

    /** 이 DB 의 글자 정렬 규칙 (예: C, ko_KR.UTF-8) */
    @NativeQuery("select datcollate from pg_database where datname = current_database()")
    String findDatabaseCollation();
}
