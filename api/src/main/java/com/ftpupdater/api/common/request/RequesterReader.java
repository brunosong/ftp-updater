package com.ftpupdater.api.common.request;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * HTTP 요청에서 "요청한 사람"(Requester)을 꺼냅니다. 모든 컨트롤러가 같은 방법으로 꺼내야 기록의 "누가·어디서"가 어긋나지 않습니다.
 */
public final class RequesterReader {

    private RequesterReader() {
    }

    /** "누가"는 토큰에서, "어디서"는 접속 IP에서. 클라이언트가 본문에 적어 보낸 값은 쓰지 않습니다. */
    public static Requester read(Jwt jwt, String clientVersion, HttpServletRequest httpRequest) {
        return new Requester(
                jwt.getSubject(),               // 누가: 토큰의 아이디
                jwt.getClaimAsString("name"),   // 누가: 토큰의 이름
                httpRequest.getRemoteAddr(),    // 어디서: 접속 IP
                ClientVersionHeader.shorten(clientVersion));
    }
}
