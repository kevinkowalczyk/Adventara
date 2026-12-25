package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Guards the layers inside the encounter feature; {@link FeatureBoundaryRulesTest} guards its public surface. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class EncounterBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String ENCOUNTERS = BASE + ".encounters";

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
    static final ArchRule encountersShouldNotDependOnNotifications = noClasses()
            .that().resideInAPackage(ENCOUNTERS + "..")
            .should().dependOnClassesThat().resideInAPackage(BASE + ".notification..")
            .because("start answers are published as events that notifications subscribe to");
}
