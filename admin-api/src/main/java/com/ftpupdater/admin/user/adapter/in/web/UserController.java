package com.ftpupdater.admin.user.adapter.in.web;

import com.ftpupdater.admin.user.application.port.in.ListUsersUseCase;
import com.ftpupdater.admin.user.domain.UserAccount;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * [입력 어댑터] 사용자 관리 API. 관리자 토큰만 들어올 수 있습니다. (SecurityConfig)
 */
@RestController
class UserController {

    private final ListUsersUseCase listUsersUseCase;

    UserController(ListUsersUseCase listUsersUseCase) {
        this.listUsersUseCase = listUsersUseCase;
    }

    /** 사용자 목록 (아이디 순서). 다음 쪽은 마지막으로 받은 아이디를 afterUsername 에 넣어 부릅니다. */
    @GetMapping("/api/admin/users")
    List<UserResponse> listUsers(
            @RequestParam(required = false) String afterUsername,
            @RequestParam(defaultValue = "100")
            @Min(value = 1, message = "size 는 1 이상이어야 합니다.")
            @Max(value = 200, message = "size 는 200 이하여야 합니다.") int size) {
        List<UserResponse> responses = new ArrayList<>();
        for (UserAccount user : listUsersUseCase.listUsers(afterUsername, size)) {
            responses.add(UserResponse.from(user));
        }
        return responses;
    }
}
