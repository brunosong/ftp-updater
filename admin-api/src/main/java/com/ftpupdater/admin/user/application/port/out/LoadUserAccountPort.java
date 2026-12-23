package com.ftpupdater.admin.user.application.port.out;

import com.ftpupdater.admin.user.domain.UserAccount;

import java.util.List;

/**
 * [출력 포트] 사용자 계정 읽기.
 */
public interface LoadUserAccountPort {

    /** 아이디 순서로 처음부터 size 명 */
    List<UserAccount> findFirstPage(int size);

    /** 아이디 순서로 afterUsername 다음부터 size 명 */
    List<UserAccount> findNextPage(String afterUsername, int size);
}
