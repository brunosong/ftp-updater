package com.ftpupdater.admin.user.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * POST /api/admin/users 요청 본문 (JSON).
 * 아이디는 소문자만 받습니다. Kim 과 kim 이 따로 있으면 기록에서 누구인지 헷갈리기 때문입니다.
 */
record CreateUserRequest(
        @NotNull(message = "아이디를 입력하세요.")
        @Pattern(regexp = "[a-z0-9][a-z0-9._-]{1,49}",
                message = "아이디는 영어 소문자·숫자로 시작하고, 소문자·숫자·점(.)·밑줄(_)·빼기(-)로 2~50자여야 합니다.")
        String username,
        @NotBlank(message = "이름을 입력하세요.")
        @Size(max = 50, message = "이름은 50자까지입니다.")
        String displayName,
        boolean admin) {
}
