package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Guards the layers inside the NPC feature; {@link FeatureBoundaryRulesTest} guards its public surface. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class NpcBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String NPC = BASE + ".npc";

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
}
