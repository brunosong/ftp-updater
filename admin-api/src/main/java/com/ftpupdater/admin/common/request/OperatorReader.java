package com.ftpupdater.admin.common.request;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * HTTP 요청에서 "바꾸는 관리자"(Operator)를 꺼냅니다. 모든 컨트롤러가 같은 방법으로 꺼내야 기록의 "누가·어디서"가 어긋나지 않습니다.
 */
public final class OperatorReader {

    private OperatorReader() {
    }

    /** "누가"는 토큰에서, "어디서"는 접속 IP에서. 클라이언트가 본문에 적어 보낸 값은 쓰지 않습니다. */
    public static Operator read(Jwt jwt, HttpServletRequest httpRequest) {
        return new Operator(jwt.getSubject(), jwt.getClaimAsString("name"), httpRequest.getRemoteAddr());
    }
}
