package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Guards the public surface of the dialogue feature after its ports-and-adapters migration. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class DialogueBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String DIALOGUE = BASE + ".dialogue";

    private static final DescribedPredicate<JavaClass> DIALOGUE_INTERNALS =
            DescribedPredicate.describe(
                    "dialogue application services, outbound ports, infrastructure or platform adapters",
                    type -> {
                        String packageName = type.getPackageName();
                        return packageName.equals(DIALOGUE + ".application.port.outbound")
                                || packageName.startsWith(DIALOGUE + ".application.service")
                                || packageName.startsWith(DIALOGUE + ".infrastructure")
                                || packageName.startsWith(DIALOGUE + ".bukkit");
                    });

    @ArchTest
    static final ArchRule dialogueApplicationShouldUseOnlyNeutralContracts = noClasses()
            .that().resideInAPackage(DIALOGUE + ".application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    DIALOGUE + ".infrastructure..", DIALOGUE + ".bukkit..",
                    "org.bukkit..", "io.papermc.paper..", "net.kyori.adventure..")
            .because("conversations run on ports; display, movement lock and menus are adapters");

    @ArchTest
    static final ArchRule dialogueListenersShouldOnlyUseInboundPortsAndTheMovementLock = noClasses()
            .that().resideInAPackage(DIALOGUE + ".bukkit.listener..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    DIALOGUE + ".infrastructure..", DIALOGUE + ".application.service..")
            .because("listeners translate platform events into inbound port calls");

    @ArchTest
    static final ArchRule otherFeaturesShouldUseDialoguesThroughItsPublicSurface = noClasses()
            .that().resideOutsideOfPackages(DIALOGUE + "..", BASE + ".bootstrap..",
                    BASE + ".shared.infrastructure.event..")
            .and().resideOutsideOfPackage(BASE)
            .should().dependOnClassesThat(DIALOGUE_INTERNALS)
            .because("other features use dialogue inbound ports, application models and domain "
                    + "values, never services, outbound ports or adapters");

    @ArchTest
    static final ArchRule dialogueShouldNotReadEncounterInfrastructureOrServices = noClasses()
            .that().resideInAPackage(DIALOGUE + "..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    BASE + ".encounters.infrastructure..", BASE + ".encounters.application.service..")
            .because("encounter state and ids are read through the encounter query ports");

    @ArchTest
    static final ArchRule onlyTheMenuAdapterShouldUseQuestPlatformClasses = noClasses()
            .that().resideInAPackage(DIALOGUE + "..")
            .and().resideOutsideOfPackage(DIALOGUE + ".bukkit.adapter..")
            .should().dependOnClassesThat().resideInAnyPackage(BASE + ".npc.bukkit..", BASE + ".quest.bukkit..")
            .because("the NPC menu is reached through NpcQuestMenuPort");
}
