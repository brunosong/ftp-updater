package com.ftpupdater.api.common.web;

/**
 * 오류 응답의 모양. 클라이언트는 message 를 그대로 화면에 보여주면 됩니다.
 * 예: { "code": "LOGIN_FAILED", "message": "아이디 또는 비밀번호가 올바르지 않습니다." }
 */
public record ApiError(String code, String message) {
}
