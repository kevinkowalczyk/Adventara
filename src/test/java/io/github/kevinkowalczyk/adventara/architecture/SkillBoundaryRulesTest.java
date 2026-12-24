package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Guards the public surface of the skills feature after its ports-and-adapters migration. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class SkillBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String SKILLS = BASE + ".skills";

    private static final DescribedPredicate<JavaClass> SKILL_INTERNALS =
            DescribedPredicate.describe("skill application services, outbound ports or infrastructure",
                    type -> {
                        String packageName = type.getPackageName();
                        return packageName.equals(SKILLS + ".application.port.outbound")
                                || packageName.startsWith(SKILLS + ".application.service")
                                || packageName.startsWith(SKILLS + ".infrastructure");
                    });

    @ArchTest
    static final ArchRule skillApplicationShouldUseOnlyNeutralContracts = noClasses()
            .that().resideInAPackage(SKILLS + ".application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    SKILLS + ".infrastructure..", SKILLS + ".bukkit..",
                    "org.bukkit..", "io.papermc.paper..", "org.jooq..")
            .because("skill use cases work on ports, ability definitions and domain values");

    @ArchTest
    static final ArchRule skillMenusAndHandlersShouldOnlyUsePublicContracts = noClasses()
            .that().resideInAPackage(SKILLS + ".bukkit..")
            .and().resideOutsideOfPackage(SKILLS + ".bukkit.adapter..")
            .should().dependOnClassesThat(SKILL_INTERNALS)
            .because("menus, commands and gameplay handlers use inbound queries; only platform "
                    + "adapters implement outgoing ports");

    @ArchTest
    static final ArchRule otherFeaturesShouldUseSkillsThroughItsPublicSurface = noClasses()
            .that().resideOutsideOfPackages(SKILLS + "..", BASE + ".bootstrap..",
                    BASE + ".shared.infrastructure.event..")
            .and().resideOutsideOfPackage(BASE)
            .should().dependOnClassesThat(SKILL_INTERNALS)
            .because("other features use skill inbound ports, application models, events and "
                    + "domain values, never the skill cache or concrete services");

    @ArchTest
    static final ArchRule rootClassesShouldNotUseSkillInternals = noClasses()
            .that().resideInAPackage(BASE)
            .should().dependOnClassesThat(SKILL_INTERNALS)
            .because("the plugin entry point and shutdown reach features through contracts");

    @ArchTest
    static final ArchRule skillsShouldNotDependOnQuests = noClasses()
            .that().resideInAPackage(SKILLS + "..")
            .should().dependOnClassesThat().resideInAPackage(BASE + ".quest..")
            .because("quests react to skill events, not the other way around");
}
