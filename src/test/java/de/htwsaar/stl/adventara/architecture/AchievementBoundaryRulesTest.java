package de.htwsaar.stl.adventara.architecture;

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

    /** Player load, save and shutdown still coordinate the achievement cache persistence. */
    private static final DescribedPredicate<JavaClass> LEGACY_PLAYER_DATA_PERSISTENCE =
            DescribedPredicate.describe("legacy achievement cache persistence service", type ->
                    type.getPackageName().startsWith(ACHIEVEMENT + ".infrastructure.cache.persistence"));

    private static final DescribedPredicate<JavaClass> ACHIEVEMENT_INTERNALS =
            DescribedPredicate.describe("achievement application services, outbound ports or infrastructure",
                    type -> {
                        String packageName = type.getPackageName();
                        return packageName.equals(ACHIEVEMENT + ".application.port")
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
                    BASE + ".shared.infrastructure.event..", BASE + ".playerdata..")
            .and().resideOutsideOfPackage(BASE)
            .should().dependOnClassesThat(ACHIEVEMENT_INTERNALS)
            .because("other features use achievement inbound ports, application models, events and "
                    + "domain values, never the achievement cache, registry or concrete services");

    @ArchTest
    static final ArchRule playerDataAndShutdownShouldOnlyUseLegacyAchievementPersistence = noClasses()
            .that().resideInAPackage(BASE + ".playerdata..")
            .or().resideInAPackage(BASE)
            .should().dependOnClassesThat(
                    ACHIEVEMENT_INTERNALS.and(LEGACY_PLAYER_DATA_PERSISTENCE.negate()))
            .because("player load/save/unload and shutdown are the documented persistence exception");

    /** Event classes are part of a feature's published signals even where they still live in infrastructure. */
    @ArchTest
    static final ArchRule achievementShouldNotReadForeignInfrastructure = noClasses()
            .that().resideInAPackage(ACHIEVEMENT + "..")
            .should().dependOnClassesThat(DescribedPredicate.describe(
                    "skills or exploration infrastructure other than published events", type -> {
                        String packageName = type.getPackageName();
                        boolean foreign = packageName.startsWith(BASE + ".skills.infrastructure")
                                || packageName.startsWith(BASE + ".exploration.infrastructure");
                        return foreign && !packageName.endsWith(".events");
                    }))
            .because("achievement providers read skills and discoveries through their query ports");
}
