package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Guards the layers inside the exploration feature; {@link FeatureBoundaryRulesTest} guards its public surface. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class ExplorationBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String EXPLORATION = BASE + ".exploration";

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
}
