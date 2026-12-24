package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Guards the public surface of the achievement feature after its ports-and-adapters migration. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class AchievementBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String ACHIEVEMENT = BASE + ".achievement";

    private static final DescribedPredicate<JavaClass> ACHIEVEMENT_INTERNALS =
            DescribedPredicate.describe("achievement application services, outbound ports or infrastructure",
                    type -> {
                        String packageName = type.getPackageName();
                        return packageName.equals(ACHIEVEMENT + ".application.port.outbound")
                                || packageName.startsWith(ACHIEVEMENT + ".application.service")
                                || packageName.startsWith(ACHIEVEMENT + ".infrastructure");
                    });

    @ArchTest
    static final ArchRule achievementApplicationShouldUseOnlyNeutralContracts = noClasses()
            .that().resideInAPackage(ACHIEVEMENT + ".application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    ACHIEVEMENT + ".infrastructure..", ACHIEVEMENT + ".bukkit..",
                    "org.bukkit..", "io.papermc.paper..", "org.jooq..")
            .because("achievement use cases work on ports, the definition source and domain values");

    @ArchTest
    static final ArchRule achievementMenusShouldOnlyUsePublicContracts = noClasses()
            .that().resideInAPackage(ACHIEVEMENT + ".bukkit..")
            .should().dependOnClassesThat(ACHIEVEMENT_INTERNALS)
            .because("the achievement menu reads its overview through the inbound query port");

    @ArchTest
    static final ArchRule otherFeaturesShouldUseAchievementsThroughItsPublicSurface = noClasses()
            .that().resideOutsideOfPackages(ACHIEVEMENT + "..", BASE + ".bootstrap..",
                    BASE + ".shared.infrastructure.event..")
            .and().resideOutsideOfPackage(BASE)
            .should().dependOnClassesThat(ACHIEVEMENT_INTERNALS)
            .because("other features use achievement inbound ports, application models, events and "
                    + "domain values, never the achievement cache, registry or concrete services");

    @ArchTest
    static final ArchRule rootClassesShouldNotUseAchievementInternals = noClasses()
            .that().resideInAPackage(BASE)
            .should().dependOnClassesThat(ACHIEVEMENT_INTERNALS)
            .because("the plugin entry point and shutdown reach features through contracts");

    @ArchTest
    static final ArchRule achievementShouldNotReadForeignInfrastructure = noClasses()
            .that().resideInAPackage(ACHIEVEMENT + "..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    BASE + ".skills.infrastructure..", BASE + ".exploration.infrastructure..")
            .because("achievement providers read skills and discoveries through their query ports");
}
