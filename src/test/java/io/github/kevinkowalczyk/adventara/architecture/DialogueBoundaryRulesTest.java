package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Guards the layers inside the dialogue feature; {@link FeatureBoundaryRulesTest} guards its public surface. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class DialogueBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String DIALOGUE = BASE + ".dialogue";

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
}
