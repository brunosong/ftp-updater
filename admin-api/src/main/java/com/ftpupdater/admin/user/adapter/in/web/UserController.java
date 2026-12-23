package com.ftpupdater.admin.user.adapter.in.web;

import com.ftpupdater.admin.user.application.port.in.ListUserChangesUseCase;
import com.ftpupdater.admin.user.application.port.in.ListUsersUseCase;
import com.ftpupdater.admin.user.application.port.in.ManageUserUseCase;
import com.ftpupdater.admin.user.application.port.in.Operator;
import com.ftpupdater.admin.user.domain.UserAccount;
import com.ftpupdater.admin.user.domain.UserChange;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * [입력 어댑터] 사용자 관리 API. 관리자 토큰만 들어올 수 있습니다. (SecurityConfig)
 *
 *   GET  /api/admin/users?fromUsername=&afterUsername=&size=   목록 (아이디 순서)
 *   POST /api/admin/users                                      추가 → 임시 비밀번호
 *   POST /api/admin/users/{id}/disable                         비활성화 (받은 토큰도 바로 막힘)
 *   POST /api/admin/users/{id}/enable                          다시 활성화
 *   POST /api/admin/users/{id}/reset-password                  비밀번호 초기화 → 임시 비밀번호
 *   GET  /api/admin/users/{id}/changes?beforeId=&size=         계정 변경 기록 (최근 것부터)
 */
@RestController
class UserController {

    private final ListUsersUseCase listUsersUseCase;
    private final ManageUserUseCase manageUserUseCase;
    private final ListUserChangesUseCase listUserChangesUseCase;

    UserController(ListUsersUseCase listUsersUseCase, ManageUserUseCase manageUserUseCase,
                   ListUserChangesUseCase listUserChangesUseCase) {
        this.listUsersUseCase = listUsersUseCase;
        this.manageUserUseCase = manageUserUseCase;
        this.listUserChangesUseCase = listUserChangesUseCase;
    }

    /**
     * 사용자 목록 (아이디 순서). 다음 쪽은 마지막으로 받은 아이디를 afterUsername 에 넣어 부릅니다.
     * fromUsername 을 넣으면 그 아이디부터 보여줍니다. (사람 찾기. afterUsername 이 있으면 쓰지 않음)
     */
    @GetMapping("/api/admin/users")
    List<UserResponse> listUsers(
            @RequestParam(required = false) String fromUsername,
            @RequestParam(required = false) String afterUsername,
            @RequestParam(defaultValue = "100")
            @Min(value = 1, message = "size 는 1 이상이어야 합니다.")
            @Max(value = 200, message = "size 는 200 이하여야 합니다.") int size) {
        List<UserResponse> responses = new ArrayList<>();
        for (UserAccount user : listUsersUseCase.listUsers(fromUsername, afterUsername, size)) {
            responses.add(UserResponse.from(user));
        }
        return responses;
    }

    @PostMapping("/api/admin/users")
    @ResponseStatus(HttpStatus.CREATED)
    PasswordIssuedResponse create(@AuthenticationPrincipal Jwt jwt, @RequestBody @Valid CreateUserRequest request,
                                  HttpServletRequest httpRequest) {
        return PasswordIssuedResponse.from(manageUserUseCase.create(
                operatorOf(jwt, httpRequest), request.username(), request.displayName().strip(), request.admin()));
    }

    @PostMapping("/api/admin/users/{userId}/disable")
    UserResponse disable(@AuthenticationPrincipal Jwt jwt, @PathVariable long userId, HttpServletRequest httpRequest) {
        return UserResponse.from(manageUserUseCase.disable(operatorOf(jwt, httpRequest), userId));
    }

    @PostMapping("/api/admin/users/{userId}/enable")
    UserResponse enable(@AuthenticationPrincipal Jwt jwt, @PathVariable long userId, HttpServletRequest httpRequest) {
        return UserResponse.from(manageUserUseCase.enable(operatorOf(jwt, httpRequest), userId));
    }

    @PostMapping("/api/admin/users/{userId}/reset-password")
    PasswordIssuedResponse resetPassword(@AuthenticationPrincipal Jwt jwt, @PathVariable long userId,
                                         HttpServletRequest httpRequest) {
        return PasswordIssuedResponse.from(manageUserUseCase.resetPassword(operatorOf(jwt, httpRequest), userId));
    }

    @GetMapping("/api/admin/users/{userId}/changes")
    List<UserChangeResponse> listChanges(
            @PathVariable long userId,
            @RequestParam(required = false) Long beforeId,
            @RequestParam(defaultValue = "100")
            @Min(value = 1, message = "size 는 1 이상이어야 합니다.")
            @Max(value = 200, message = "size 는 200 이하여야 합니다.") int size) {
        List<UserChangeResponse> responses = new ArrayList<>();
        for (UserChange change : listUserChangesUseCase.listChanges(userId, beforeId, size)) {
            responses.add(UserChangeResponse.from(change));
        }
        return responses;
    }

    /** "누가"는 토큰에서, "어디서"는 접속 IP에서 꺼냅니다. */
    private static Operator operatorOf(Jwt jwt, HttpServletRequest httpRequest) {
        return new Operator(jwt.getSubject(), jwt.getClaimAsString("name"), httpRequest.getRemoteAddr());
    }
}
