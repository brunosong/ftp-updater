package com.ftpupdater.admin.user.domain;

import java.time.Instant;

/**
 * [도메인] 관리자가 보는 사용자 계정.
 * 비밀번호(해시)는 관리자도 볼 필요가 없어서 아예 담지 않습니다.
 *
 * @param lastLoginAt 한 번도 로그인하지 않았으면 null
 * @param loginVersion 로그인 번호. 토큰의 번호와 다르면 그 토큰은 못 씀 (LoginCheck)
 */
public record UserAccount(Long id, String username, String displayName, boolean enabled, boolean admin,
                          Instant createdAt, Instant lastLoginAt, int loginVersion) {
}
