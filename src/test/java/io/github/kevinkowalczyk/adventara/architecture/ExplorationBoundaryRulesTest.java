package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Guards the public surface of the exploration feature after its ports-and-adapters migration. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class ExplorationBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String EXPLORATION = BASE + ".exploration";

    /** Player load, save and shutdown still coordinate the discovery cache persistence. */
    private static final DescribedPredicate<JavaClass> LEGACY_PLAYER_DATA_PERSISTENCE =
            DescribedPredicate.describe("legacy discovery cache persistence service", type ->
                    type.getPackageName().startsWith(EXPLORATION + ".infrastructure.cache.persistence"));

    private static final DescribedPredicate<JavaClass> EXPLORATION_INTERNALS =
            DescribedPredicate.describe(
                    "exploration application services, outbound ports, infrastructure or platform code",
                    type -> {
                        String packageName = type.getPackageName();
                        return packageName.equals(EXPLORATION + ".application.port.outbound")
                                || packageName.startsWith(EXPLORATION + ".application.service")
                                || packageName.startsWith(EXPLORATION + ".infrastructure")
                                || packageName.startsWith(EXPLORATION + ".bukkit");
                    });

    @ArchTest
    static final ArchRule explorationApplicationShouldUseOnlyNeutralContracts = noClasses()
            .that().resideInAPackage(EXPLORATION + ".application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    EXPLORATION + ".infrastructure..", EXPLORATION + ".bukkit..",
                    BASE + ".playerdata.cache..", "org.bukkit..", "io.papermc.paper..", "org.jooq..")
            .because("discovery use cases work on ports; dirty marking goes through the store");

    @ArchTest
    static final ArchRule explorationListenersShouldOnlyUseInboundPorts = noClasses()
            .that().resideInAPackage(EXPLORATION + ".bukkit.listener..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    EXPLORATION + ".infrastructure..", EXPLORATION + ".application.service..",
                    EXPLORATION + ".application.port.outbound")
            .because("listeners capture platform values and call inbound ports");

    @ArchTest
    static final ArchRule otherFeaturesShouldUseExplorationThroughItsPublicSurface = noClasses()
            .that().resideOutsideOfPackages(EXPLORATION + "..", BASE + ".bootstrap..",
                    BASE + ".shared.infrastructure.event..", BASE + ".playerdata..")
            .and().resideOutsideOfPackage(BASE)
            .should().dependOnClassesThat(EXPLORATION_INTERNALS)
            .because("other features use exploration inbound ports, events and domain values");

    @ArchTest
    static final ArchRule playerDataAndShutdownShouldOnlyUseLegacyDiscoveryPersistence = noClasses()
            .that().resideInAPackage(BASE + ".playerdata..")
            .or().resideInAPackage(BASE)
            .should().dependOnClassesThat(
                    EXPLORATION_INTERNALS.and(LEGACY_PLAYER_DATA_PERSISTENCE.negate()))
            .because("player load/save/unload and shutdown are the documented persistence exception");
}
