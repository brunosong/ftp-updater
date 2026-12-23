package com.ftpupdater.api.user;

/**
 * 아이디/비밀번호 확인에 성공한 사용자 정보. (비밀번호는 들어 있지 않습니다)
 *
 * @param admin 관리자인지 (관리자 페이지를 쓸 수 있는지)
 * @param loginVersion 로그인 번호. 토큰에 넣어 두고 요청마다 견줍니다. (LoginCheck)
 */
public record AuthenticatedUser(Long id, String username, String displayName, boolean admin, int loginVersion) {
}
