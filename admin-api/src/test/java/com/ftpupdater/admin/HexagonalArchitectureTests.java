package com.ftpupdater.admin;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * 헥사고날 아키텍처 규칙 검사 (모든 모듈에 똑같이 적용).
 *
 *   adapter.in  →  application(포트)  ←  adapter.out
 *                        ↓
 *                     domain
 *
 * 안쪽(domain, application)은 바깥쪽(adapter)을 몰라야 합니다.
 */
class HexagonalArchitectureTests {

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.ftpupdater.admin");

    @Test
    void 도메인은_스프링_DB_바깥계층을_모른다() {
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..", "jakarta..", "..application..", "..adapter..")
                .check(classes);
    }

    @Test
    void 애플리케이션은_어댑터를_모른다() {
        noClasses().that().resideInAPackage("..application..")
                .should().dependOnClassesThat().resideInAPackage("..adapter..")
                .check(classes);
    }

    @Test
    void 입력_어댑터는_출력_어댑터를_직접_쓰지_않는다() {
        noClasses().that().resideInAPackage("..adapter.in..")
                .should().dependOnClassesThat().resideInAPackage("..adapter.out..")
                .check(classes);
    }
}
