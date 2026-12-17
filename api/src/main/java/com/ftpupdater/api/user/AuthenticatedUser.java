package com.ftpupdater.api.user;

/**
 * 아이디/비밀번호 확인에 성공한 사용자 정보. (비밀번호는 들어 있지 않습니다)
 *
 * @param admin 관리자인지 (관리자 페이지를 쓸 수 있는지)
 */
public record AuthenticatedUser(Long id, String username, String displayName, boolean admin) {
}
