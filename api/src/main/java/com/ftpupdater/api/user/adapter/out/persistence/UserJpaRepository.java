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
}
