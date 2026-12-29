package com.ftpupdater.api.event.domain;

import java.util.List;

/**
 * 보낼 곳 하나의 "어디로, 어떤 모양으로 보내나" 설정.
 *
 * @param id           보낼 곳 번호
 * @param name         이름 (로그에 씀)
 * @param httpMethod   POST, PUT, PATCH, DELETE
 * @param url          주소. 빈칸이 있을 수 있음
 * @param bodyType     본문 종류
 * @param bodyTemplate 빈칸이 있는 본문 (NONE 이면 null)
 * @param headers      함께 보낼 헤더
 */
public record SendTarget(long id, String name, String httpMethod, String url, BodyType bodyType, String bodyTemplate,
                         List<Header> headers) {

    public enum BodyType { NONE, JSON, FORM }

    /** @param secret true 면 value 가 암호화되어 있음 (인증 키 등) */
    public record Header(String name, String value, boolean secret) {
    }
}
