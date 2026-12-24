package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Guards the layers inside the blocktracker feature; {@link FeatureBoundaryRulesTest} guards its public surface. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class BlockTrackerBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String BLOCKTRACKER = BASE + ".blocktracker";

    @ArchTest
    static final ArchRule blocktrackerApplicationShouldUseOnlyNeutralContracts = noClasses()
            .that().resideInAPackage(BLOCKTRACKER + ".application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    BLOCKTRACKER + ".infrastructure..", BLOCKTRACKER + ".bukkit..",
                    "org.bukkit..", "io.papermc.paper..", "org.jooq..", "it.unimi..")
            .because("tracking use cases work on ports, block positions and placement statuses; "
                    + "primitive collections stay between cache, coordinator and repository");

    @ArchTest
    static final ArchRule blocktrackerPlatformCodeShouldOnlyUseInboundPorts = noClasses()
            .that().resideInAPackage(BLOCKTRACKER + ".bukkit..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    BLOCKTRACKER + ".infrastructure..", BLOCKTRACKER + ".application.service..",
                    BLOCKTRACKER + ".application.port.outbound")
            .because("platform adapters translate events into inbound port calls");
}
