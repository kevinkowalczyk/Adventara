package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Guards the public surface of the encounter feature after its ports-and-adapters migration. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class EncounterBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String ENCOUNTERS = BASE + ".encounters";

    /** Player load, save and shutdown still coordinate the encounter cache persistence. */
    private static final DescribedPredicate<JavaClass> LEGACY_PLAYER_DATA_PERSISTENCE =
            DescribedPredicate.describe("legacy encounter cache persistence service", type ->
                    type.getPackageName().startsWith(ENCOUNTERS + ".infrastructure.cache.persistence"));

    /** The plugin entry point registers definitions after migration and before listeners start. */
    private static final DescribedPredicate<JavaClass> DEFINITION_REGISTRAR =
            DescribedPredicate.describe("encounter definition registrar", type ->
                    type.getName().equals(ENCOUNTERS
                            + ".infrastructure.definition.registry.EncounterDefinitionRegistrar"));

    private static final DescribedPredicate<JavaClass> ENCOUNTER_INTERNALS =
            DescribedPredicate.describe(
                    "encounter application services, outbound ports, infrastructure or platform code",
                    type -> {
                        String packageName = type.getPackageName();
                        return packageName.equals(ENCOUNTERS + ".application.port.outbound")
                                || packageName.startsWith(ENCOUNTERS + ".application.service")
                                || packageName.startsWith(ENCOUNTERS + ".infrastructure")
                                || packageName.startsWith(ENCOUNTERS + ".bukkit");
                    });

    @ArchTest
    static final ArchRule encounterApplicationShouldUseOnlyNeutralContracts = noClasses()
            .that().resideInAPackage(ENCOUNTERS + ".application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    ENCOUNTERS + ".infrastructure..", ENCOUNTERS + ".bukkit..",
                    "org.bukkit..", "io.papermc.paper..", "org.jooq..")
            .because("encounter use cases work on ports and domain values");

    @ArchTest
    static final ArchRule encounterListenersShouldOnlyUseInboundPorts = noClasses()
            .that().resideInAnyPackage(ENCOUNTERS + ".bukkit.listener..", ENCOUNTERS + ".bukkit.bossbar..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    ENCOUNTERS + ".infrastructure..", ENCOUNTERS + ".application.service..")
            .orShould().dependOnClassesThat().haveFullyQualifiedName(
                    ENCOUNTERS + ".application.port.outbound.EncounterStartFeedback")
            .because("platform listeners translate events into inbound port calls; feedback is the "
                    + "use case's responsibility");

    @ArchTest
    static final ArchRule otherFeaturesShouldUseEncountersThroughItsPublicSurface = noClasses()
            .that().resideOutsideOfPackages(ENCOUNTERS + "..", BASE + ".bootstrap..",
                    BASE + ".shared.infrastructure.event..", BASE + ".playerdata..")
            .and().resideOutsideOfPackage(BASE)
            .should().dependOnClassesThat(ENCOUNTER_INTERNALS)
            .because("other features use encounter inbound ports, application models, events and "
                    + "domain values, never services, caches or adapters");

    @ArchTest
    static final ArchRule playerDataAndShutdownShouldOnlyUseLegacyEncounterPersistence = noClasses()
            .that().resideInAPackage(BASE + ".playerdata..")
            .or().resideInAPackage(BASE)
            .should().dependOnClassesThat(ENCOUNTER_INTERNALS
                    .and(LEGACY_PLAYER_DATA_PERSISTENCE.negate())
                    .and(DEFINITION_REGISTRAR.negate()))
            .because("player load/save/unload and shutdown are the documented persistence exception");

    @ArchTest
    static final ArchRule encountersShouldNotDependOnNotifications = noClasses()
            .that().resideInAPackage(ENCOUNTERS + "..")
            .should().dependOnClassesThat().resideInAPackage(BASE + ".notification..")
            .because("start answers are published as events that notifications subscribe to");
}
