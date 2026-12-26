package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Keeps the test suite fast and parallel-safe (see docs/testing.md). */
@AnalyzeClasses(
        packages = "io.github.kevinkowalczyk.adventara",
        importOptions = ImportOption.OnlyIncludeTests.class
)
public class TestSuiteRulesTest {

    private static final String BOOTSTRAP_SMOKE_TEST =
            "io.github.kevinkowalczyk.adventara.bootstrap.ApplicationWiringSmokeTest";
    private static final String QUESTS_ONLY_SMOKE_TEST =
            "io.github.kevinkowalczyk.adventara.bootstrap.QuestsOnlyWiringSmokeTest";
    private static final String BUKKIT_SMOKE_TEST =
            "io.github.kevinkowalczyk.adventara.bukkit.BukkitAdapterContextTest";

    /** MockBukkit has one global server; only adapter tests in bukkit packages need it. */
    @ArchTest
    static final ArchRule mockBukkitShouldOnlyBeUsedByBukkitTests =
            noClasses()
                    .that().resideOutsideOfPackages("..bukkit..", "..testsupport.mockbukkit..")
                    .should().dependOnClassesThat().resideInAPackage("org.mockbukkit..")
                    .because("only Bukkit adapters need a MockBukkit server");

    /** Core logic is tested without Spring; contexts start only in the wiring smoke tests. */
    @ArchTest
    static final ArchRule springTestSupportShouldOnlyBeUsedBySmokeTests =
            noClasses()
                    .that().doNotHaveFullyQualifiedName(BOOTSTRAP_SMOKE_TEST)
                    .and().doNotHaveFullyQualifiedName(QUESTS_ONLY_SMOKE_TEST)
                    .and().doNotHaveFullyQualifiedName(BUKKIT_SMOKE_TEST)
                    .should().dependOnClassesThat().resideInAPackage("org.springframework.test..")
                    .orShould().dependOnClassesThat().haveFullyQualifiedName(
                            "org.springframework.context.annotation.AnnotationConfigApplicationContext")
                    .because("Spring stays in the wiring smoke tests");
}
