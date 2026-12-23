package com.ftpupdater.admin.user.application.port.in;

import com.ftpupdater.admin.common.request.Operator;
import com.ftpupdater.admin.user.domain.UserAccount;

/**
 * [입력 포트] 계정 추가, 비활성화·활성화, 관리자 정하기, 비밀번호 초기화.
 * 모두 변경 기록(UserChange)을 같은 트랜잭션에서 남깁니다. 기록을 남기지 못하면 변경도 되지 않습니다.
 * 계정을 지우는 기능은 없습니다. 지우면 파일 기록의 "누가"가 누구였는지 알 수 없게 되어서 비활성화만 합니다.
 */
public interface ManageUserUseCase {

    /** 계정을 만들고 임시 비밀번호를 돌려줍니다. 같은 아이디가 있으면 UsernameTakenException */
    PasswordIssued create(Operator operator, String username, String displayName, boolean admin);

    /** 로그인하지 못하게 합니다. 이미 받은 토큰도 바로 막힙니다. 자기 자신은 CannotDisableSelfException */
    UserAccount disable(Operator operator, long userId);

    /** 다시 로그인할 수 있게 합니다. 예전 토큰은 살아나지 않습니다. */
    UserAccount enable(Operator operator, long userId);

    /** 관리자로 정하거나 관리자에서 뺍니다. 받은 토큰은 바로 막혀서 새로 로그인해야 합니다. 자기 자신을 빼는 것은 CannotRevokeSelfException */
    UserAccount changeAdmin(Operator operator, long userId, boolean admin);

    /** 임시 비밀번호로 바꾸고 돌려줍니다. 이미 받은 토큰은 바로 막힙니다. */
    PasswordIssued resetPassword(Operator operator, long userId);
}
