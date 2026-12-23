package com.ftpupdater.admin.common.request;

/**
 * 계정이나 권한을 바꾸는 관리자. 변경 기록의 "누가 · 어디서"가 됩니다. (OperatorReader 가 만듦)
 */
public record Operator(String username, String displayName, String clientIp) {
}
