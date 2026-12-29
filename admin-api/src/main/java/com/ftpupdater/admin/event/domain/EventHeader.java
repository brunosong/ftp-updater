package com.ftpupdater.admin.event.domain;

/**
 * [도메인] 보낼 곳을 부를 때 함께 보내는 헤더 하나.
 *
 * @param value  값. 비밀(secret)이면 DB 에서 읽어 온 것은 언제나 null 입니다. (암호화된 값도 꺼내지 않음)
 *               저장할 때 null 이면 "지금 저장된 값을 그대로 두라"는 뜻
 * @param secret 인증 키처럼 화면에 다시 보여주면 안 되는 값인지
 */
public record EventHeader(String name, String value, boolean secret) {
}
