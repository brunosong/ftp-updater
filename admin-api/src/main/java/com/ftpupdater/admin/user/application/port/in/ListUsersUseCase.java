package com.ftpupdater.admin.user.application.port.in;

import com.ftpupdater.admin.user.domain.UserAccount;

import java.util.List;

/**
 * [입력 포트] 사용자 목록 보기.
 */
public interface ListUsersUseCase {

    /**
     * 아이디 순서로 한 쪽을 돌려줍니다.
     *
     * @param fromUsername  이 아이디부터(포함). 처음부터 보려면 null
     * @param afterUsername 이 아이디 다음부터. 첫 쪽이면 null. 있으면 fromUsername 은 보지 않음
     * @param size          가져올 수
     */
    List<UserAccount> listUsers(String fromUsername, String afterUsername, int size);
}
