package com.ftpupdater.admin.common.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * 모든 API 요청을 한 줄씩 로그로 남깁니다.
 * 예: HTTP GET /api/admin/users -> 200 (35ms) from 127.0.0.1
 *
 * 요청마다 짧은 요청 ID(requestId)를 붙여서, 같은 요청에서 나온 로그끼리 묶어 볼 수 있게 합니다.
 * (요청 본문은 비밀번호가 들어 있을 수 있어서 남기지 않습니다)
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE) // 보안 필터보다 먼저 실행 → 인증 실패(401)도 기록됩니다
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("http");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.currentTimeMillis();
        MDC.put("requestId", UUID.randomUUID().toString().substring(0, 8));
        try {
            chain.doFilter(request, response);
        } finally {
            long elapsed = System.currentTimeMillis() - start;
            int status = response.getStatus();
            String line = "HTTP {} {} -> {} ({}ms) from {}";
            Object[] args = {request.getMethod(), request.getRequestURI(), status, elapsed, request.getRemoteAddr()};
            if (status >= 500) log.error(line, args);
            else if (status >= 400) log.warn(line, args);
            else log.info(line, args);
            MDC.remove("requestId");
        }
    }
}
