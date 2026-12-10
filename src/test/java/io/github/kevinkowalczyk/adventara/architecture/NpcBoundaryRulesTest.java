package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Guards the public surface of the NPC feature after its ports-and-adapters migration. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class NpcBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String NPC = BASE + ".npc";

    private static final DescribedPredicate<JavaClass> NPC_INTERNALS =
            DescribedPredicate.describe(
                    "NPC application services, outbound ports, infrastructure or platform code",
                    type -> {
                        String packageName = type.getPackageName();
                        return packageName.equals(NPC + ".application.port.outbound")
                                || packageName.startsWith(NPC + ".application.service")
                                || packageName.startsWith(NPC + ".infrastructure")
                                || packageName.startsWith(NPC + ".bukkit");
                    });

    @ArchTest
    static final ArchRule npcApplicationShouldUseOnlyNeutralContracts = noClasses()
            .that().resideInAPackage(NPC + ".application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    NPC + ".infrastructure..", NPC + ".bukkit..", "org.bukkit..", "io.papermc.paper..")
            .because("NPC use cases work on ports and domain values");

    @ArchTest
    static final ArchRule npcListenersShouldOnlyUseInboundAndMenuPorts = noClasses()
            .that().resideInAPackage(NPC + ".bukkit.listener..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    NPC + ".infrastructure..", NPC + ".application.service..")
            .because("listeners translate platform events into inbound port calls");

    @ArchTest
    static final ArchRule otherFeaturesShouldUseNpcsThroughItsPublicSurface = noClasses()
            .that().resideOutsideOfPackages(NPC + "..", BASE + ".bootstrap..",
                    BASE + ".shared.infrastructure.event..")
            .and().resideOutsideOfPackage(BASE)
            .should().dependOnClassesThat(NPC_INTERNALS)
            .because("other features read NPCs through NpcCatalogQuery and domain values");

    @ArchTest
    static final ArchRule onlyTheMenuAdapterShouldTouchQuestPlatformClasses = noClasses()
            .that().resideInAPackage(NPC + "..")
            .and().resideOutsideOfPackage(NPC + ".bukkit.adapter..")
            .should().dependOnClassesThat().resideInAPackage(BASE + ".quest.bukkit..")
            .because("the NPC quest menu is reached through NpcQuestMenuPort");

    @ArchTest
    static final ArchRule npcShouldNotDependOnBlocktrackerInfrastructure = noClasses()
            .that().resideInAPackage(NPC + "..")
            .should().dependOnClassesThat().resideInAPackage(BASE + ".blocktracker.infrastructure..")
            .because("shared helpers such as ChunkKeys live in the shared package");
}
