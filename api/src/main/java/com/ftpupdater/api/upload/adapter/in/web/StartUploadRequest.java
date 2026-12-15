package com.ftpupdater.api.upload.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * 업로드 시작 요청 (클라이언트가 보내는 것).
 * "누가", "언제", "어디서(IP)" 는 여기에 없습니다. 클라이언트가 보낸 값은 위조될 수 있어서 서버가 직접 정합니다.
 */
record StartUploadRequest(

        @NotBlank(message = "파일 이름을 입력하세요.")
        @Size(max = 255, message = "파일 이름은 255자까지 가능합니다.")
        // "." ".." 이름과 / \ 글자 금지 (저장소의 다른 폴더에 쓰는 것을 막음)
        @Pattern(regexp = "^(?!\\.\\.?$)[^/\\\\]+$", message = "파일 이름에 / 또는 \\ 를 쓰거나 . .. 만으로 지을 수 없습니다.")
        String fileName,

        @PositiveOrZero(message = "파일 크기가 올바르지 않습니다.")
        long fileSize,

        @NotBlank(message = "파일 해시를 입력하세요.")
        @Pattern(regexp = "^[0-9a-f]{64}$", message = "파일 해시는 SHA-256 (소문자 16진수 64자리) 여야 합니다.")
        String fileHash,

        // 예: "/" 또는 "/images" 또는 "/images/banner" (끝에 / 없이)
        // 각 폴더 이름이 "." 이나 ".." 이면 안 됩니다. (/images/../.. 처럼 저장소의 다른 곳으로 빠져나가는 것을 막음)
        @NotBlank(message = "올릴 폴더를 입력하세요.")
        @Size(max = 500, message = "폴더 경로는 500자까지 가능합니다.")
        @Pattern(regexp = "^/((?!\\.\\.?(/|$))[^/\\\\]+(/(?!\\.\\.?(/|$))[^/\\\\]+)*)?$",
                message = "폴더 경로는 /images/banner 같은 모양이어야 합니다. (. 이나 .. 폴더는 쓸 수 없음)")
        String folderPath) {
}
