package com.ftpupdater.api.upload.adapter.in.web;

/**
 * 내려받기 준비 응답.
 *
 * @param fileSize 받을 파일 크기. 클라이언트는 다 받은 뒤 크기가 같은지 확인합니다.
 * @param direct   true 면 url(저장소의 임시 내려받기 주소)에서 직접 GET (로그인 토큰을 붙이지 않음)
 *                 false 면 url(이 서버 주소)에서 로그인 토큰을 붙여 GET
 * @param url      받을 주소
 */
record DownloadResponse(String folderPath, String fileName, long fileSize, boolean direct, String url) {
}
