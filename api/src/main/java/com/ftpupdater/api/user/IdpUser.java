package com.ftpupdater.api.user;

/**
 * IdP(로그인 서버)가 확인해 준 사람.
 *
 * @param issuer  어느 IdP 인지 (IdP 주소)
 * @param subject 그 IdP 의 고유번호. 이름이나 이메일이 바뀌어도 그대로입니다.
 * @param name    이름 (없을 수 있음)
 * @param email   이메일 (없을 수 있음)
 */
public record IdpUser(String issuer, String subject, String name, String email) {
}
