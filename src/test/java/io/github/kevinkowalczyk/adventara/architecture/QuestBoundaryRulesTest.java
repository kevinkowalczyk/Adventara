package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Guards the public surface of the quest feature after its ports-and-adapters migration. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class QuestBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String QUEST = BASE + ".quest";

    /** Player load/save still coordinates the quest cache persistence (playerdata migration pending). */
    private static final DescribedPredicate<JavaClass> LEGACY_PLAYER_DATA_PERSISTENCE =
            DescribedPredicate.describe("legacy quest cache persistence services", type ->
                    type.getPackageName().startsWith(QUEST + ".infrastructure.status.cache.persistence")
                            || type.getPackageName().startsWith(QUEST + ".infrastructure.progress.cache.persistence"));

    private static final DescribedPredicate<JavaClass> QUEST_INTERNALS =
            DescribedPredicate.describe("quest application services, outbound ports or infrastructure", type -> {
                String packageName = type.getPackageName();
                boolean outboundPort = packageName.equals(QUEST + ".application.port.outbound")
                        && !type.getSimpleName().equals("QuestSourceCatalog");
                return outboundPort
                        || packageName.startsWith(QUEST + ".application.service")
                        || packageName.startsWith(QUEST + ".infrastructure");
            });

    @ArchTest
    static final ArchRule questMenusShouldOnlyUseInboundPorts = noClasses()
            .that().resideInAPackage(QUEST + ".bukkit..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    QUEST + ".infrastructure..", QUEST + ".application.service..")
            .because("quest menus, tracker and commands read and act through inbound ports");

    @ArchTest
    static final ArchRule otherFeaturesShouldUseQuestThroughItsPublicSurface = noClasses()
            .that().resideOutsideOfPackages(QUEST + "..", BASE + ".bootstrap..",
                    BASE + ".shared.infrastructure.event..")
            .and().resideOutsideOfPackage(BASE)
            .and().resideOutsideOfPackage(BASE + ".playerdata..")
            .should().dependOnClassesThat(QUEST_INTERNALS)
            .because("other features use quest inbound ports, application results and domain "
                    + "values; QuestSourceCatalog is shared for configuration validation, and the "
                    + "generated subscriber index and composition root may reference adapters");

    @ArchTest
    static final ArchRule playerDataShouldOnlyUseLegacyQuestPersistence = noClasses()
            .that().resideInAPackage(BASE + ".playerdata..")
            .should().dependOnClassesThat(QUEST_INTERNALS.and(LEGACY_PLAYER_DATA_PERSISTENCE.negate()))
            .because("player load and save is the documented exception until playerdata is migrated");
}
