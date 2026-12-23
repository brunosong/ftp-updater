package com.ftpupdater.admin;

import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * 테스트를 시작할 때 테스트 DB 를 비우고, api 의 Flyway SQL 로 표를 처음부터 다시 만듭니다.
 * 그래서 테스트는 늘 "방금 만든 DB" 에서 시작하고, SQL 파일이 실제로 잘 도는지도 매번 확인됩니다.
 *
 * test 프로필에서만 동작합니다. (운영·개발 DB 를 비우는 일은 없음: 그쪽은 clean-disabled: true)
 */
@Configuration
@Profile("test")
class TestDatabaseReset {

    @Bean
    FlywayMigrationStrategy cleanThenMigrate() {
        return flyway -> {
            flyway.clean();
            flyway.migrate();
        };
    }
}
