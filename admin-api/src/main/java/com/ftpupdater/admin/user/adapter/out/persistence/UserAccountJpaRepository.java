package com.ftpupdater.admin.user.adapter.out.persistence;

import org.springframework.data.domain.Limit;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * app_user 읽기. username 의 UNIQUE 인덱스 순서대로 필요한 만큼만 읽습니다.
 */
interface UserAccountJpaRepository extends Repository<UserAccountJpaEntity, Long> {

    List<UserAccountJpaEntity> findAllByOrderByUsernameAsc(Limit limit);

    List<UserAccountJpaEntity> findByUsernameGreaterThanOrderByUsernameAsc(String afterUsername, Limit limit);
}
