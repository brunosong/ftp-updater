package com.ftpupdater.api.user.adapter.in.startup;

import com.ftpupdater.api.user.application.port.in.CreateInitialAdminUseCase;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * [입력 어댑터] 서버가 켜질 때 한 번 실행됩니다.
 * 웹 요청 대신 "서버 시작"이 입력이 되는 어댑터라고 보면 됩니다.
 */
@Component
class InitialAdminRunner implements ApplicationRunner {

    private final CreateInitialAdminUseCase createInitialAdmin;
    private final InitialAdminProperties properties;

    InitialAdminRunner(CreateInitialAdminUseCase createInitialAdmin, InitialAdminProperties properties) {
        this.createInitialAdmin = createInitialAdmin;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        createInitialAdmin.prepareInitialAdmin(properties.username(), properties.password(), properties.displayName());
    }
}
