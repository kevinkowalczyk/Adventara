package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Guards the layers inside the achievement feature; {@link FeatureBoundaryRulesTest} guards its public surface. */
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
}
