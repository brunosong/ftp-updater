package com.ftpupdater.admin.user.adapter.out.persistence;

import org.springframework.data.domain.Limit;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * user_change_record 넣기와 읽기. 고치기·지우기 메서드가 아예 없도록 JpaRepository 대신 Repository 를 씁니다.
 */
interface UserChangeJpaRepository extends Repository<UserChangeJpaEntity, Long> {

    UserChangeJpaEntity save(UserChangeJpaEntity entity);

    List<UserChangeJpaEntity> findByTargetUserIdOrderByIdDesc(Long targetUserId, Limit limit);

    List<UserChangeJpaEntity> findByTargetUserIdAndIdLessThanOrderByIdDesc(Long targetUserId, Long beforeId, Limit limit);
}
