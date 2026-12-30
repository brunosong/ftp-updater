package com.ftpupdater.api.user.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

interface UserJpaRepository extends JpaRepository<UserJpaEntity, Long> {

    Optional<UserJpaEntity> findByUsername(String username);

    boolean existsByAdminTrueAndEnabledTrue();

    @Modifying
    @Query("update UserJpaEntity u set u.lastLoginAt = :at where u.id = :userId")
    void updateLastLoginAt(@Param("userId") Long userId, @Param("at") Instant at);

    @Query(value = "SELECT * FROM app_user WHERE idp_issuer = :issuer AND idp_subject = :subject", nativeQuery = true)
    Optional<UserJpaEntity> findByIdp(@Param("issuer") String issuer, @Param("subject") String subject);

    @Modifying
    @Query(value = """
            INSERT INTO app_user (username, display_name, enabled, admin, created_at, idp_issuer, idp_subject)
            VALUES (:username, :displayName, true, :admin, :createdAt, :issuer, :subject)
            ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    void insertIdpUserIfAbsent(@Param("issuer") String issuer, @Param("subject") String subject,
                               @Param("username") String username, @Param("displayName") String displayName,
                               @Param("admin") boolean admin, @Param("createdAt") Instant createdAt);

    @Modifying
    @Query("update UserJpaEntity u set u.displayName = :displayName, u.lastLoginAt = :at where u.id = :userId")
    void updateLogin(@Param("userId") Long userId, @Param("displayName") String displayName, @Param("at") Instant at);
}
