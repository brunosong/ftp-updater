package com.ftpupdater.admin;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/**
 * Spring Modulith 모듈 규칙 검사.
 *   - 모듈끼리 순환 참조가 없는지
 *   - 다른 모듈의 안쪽(공개되지 않은 패키지)을 쓰지 않았는지
 *   - package-info.java 의 allowedDependencies 를 지켰는지
 */
class ModularityTests {

    private final ApplicationModules modules = ApplicationModules.of(AdminApiApplication.class);

    @Test
    void 모듈_규칙을_지킨다() {
        modules.forEach(System.out::println); // 모듈 목록을 테스트 로그에 출력
        modules.verify();
    }

    /** build/spring-modulith-docs 폴더에 모듈 구조 그림(PlantUML)과 설명 문서를 만듭니다. */
    @Test
    void 모듈_문서를_만든다() {
        new Documenter(modules).writeDocumentation();
    }
}
