package com.ftpupdater.admin.user.adapter.out.persistence;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * app_user 읽기와 필요한 칸만 바꾸기. 목록은 username 의 UNIQUE 인덱스 순서대로 필요한 만큼만 읽습니다.
 *
 * 바꾸는 SQL 은 엔티티를 거치지 않으므로, 실행한 뒤 JPA 가 기억하던 예전 값을 비웁니다. (clearAutomatically)
 */
interface UserAccountJpaRepository extends Repository<UserAccountJpaEntity, Long> {

    Optional<UserAccountJpaEntity> findById(Long id);

    Optional<UserAccountJpaEntity> findByUsername(String username);

    List<UserAccountJpaEntity> findAllByOrderByUsernameAsc(Limit limit);

    List<UserAccountJpaEntity> findByUsernameGreaterThanOrderByUsernameAsc(String afterUsername, Limit limit);

    List<UserAccountJpaEntity> findByUsernameGreaterThanEqualOrderByUsernameAsc(String fromUsername, Limit limit);

    /** 넣은 줄 수. 같은 아이디가 있으면 0 (동시에 두 관리자가 만들어도 DB 가 하나만 받아 줌) */
    @Modifying(clearAutomatically = true)
    @Query(nativeQuery = true, value = """
            INSERT INTO app_user (username, password_hash, display_name, enabled, admin, created_at)
            VALUES (:username, :passwordHash, :displayName, true, :admin, :createdAt)
            ON CONFLICT (username) DO NOTHING
            """)
    int insertIfAbsent(@Param("username") String username, @Param("passwordHash") String passwordHash,
                       @Param("displayName") String displayName, @Param("admin") boolean admin,
                       @Param("createdAt") Instant createdAt);

    /** 바꾼 줄 수. 이미 그 상태이면 0 */
    @Modifying(clearAutomatically = true)
    @Query(nativeQuery = true, value = """
            UPDATE app_user SET enabled = :enabled, login_version = login_version + 1
            WHERE id = :userId AND enabled <> :enabled
            """)
    int changeEnabled(@Param("userId") long userId, @Param("enabled") boolean enabled);

    /** 바꾼 줄 수. 이미 그 상태이면 0 */
    @Modifying(clearAutomatically = true)
    @Query(nativeQuery = true, value = """
            UPDATE app_user SET admin = :admin, login_version = login_version + 1
            WHERE id = :userId AND admin <> :admin
            """)
    int changeAdmin(@Param("userId") long userId, @Param("admin") boolean admin);

    @Modifying(clearAutomatically = true)
    @Query(nativeQuery = true, value = """
            UPDATE app_user SET password_hash = :passwordHash, login_version = login_version + 1
            WHERE id = :userId
            """)
    int changePassword(@Param("userId") long userId, @Param("passwordHash") String passwordHash);
}
