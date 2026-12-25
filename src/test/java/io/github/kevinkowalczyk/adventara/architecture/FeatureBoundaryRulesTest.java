package io.github.kevinkowalczyk.adventara.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Guards the public surface of every feature, including new ones. Other features may use domain
 * values, application models and inbound ports, and may implement an outbound port. Everything else is
 * internal. The rules of a single feature live in its own {@code <Feature>BoundaryRulesTest}.
 */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class FeatureBoundaryRulesTest {

    /** The top-level {@code bukkit} package is shared platform code, not the adapter layer of a feature. */
    private static final Pattern INTERNALS = Pattern.compile("(?!bukkit\\.)[a-z]+\\."
            + "(application\\.service|application\\.port\\.outbound|infrastructure|bukkit)\\..*");

    /** Deliberate accesses. An entry whose access no longer exists fails the test and must be removed. */
    private static final Set<String> ALLOWED = Set.of(
            // The entry points start and stop features in a fixed order.
            "Adventara -> blocktracker.bukkit.LoadedChunkInitializer",
            "Adventara -> encounters.infrastructure.definition.registry.EncounterDefinitionRegistrar",
            "Adventara -> npc.bukkit.listener.NpcSpawner",
            "Adventara -> quest.infrastructure.definition.QuestDefinitionCleanupMode",
            "Adventara -> quest.infrastructure.definition.QuestDefinitionSynchronizer",
            "PluginShutdown -> playerdata.application.port.outbound.PlayerSessionEndParticipant",
            // The shared platform listeners and the skill listener capture gameplay sources.
            "bukkit.listener.BlockBreakEventPublisher -> gameplay.bukkit.adapter.BukkitBlockSourceFactory",
            "bukkit.listener.BlockBreakListener -> gameplay.bukkit.adapter.BukkitBlockSourceFactory",
            "bukkit.listener.PlayerKillListener -> gameplay.bukkit.adapter.BukkitEnemyKeyFactory",
            "skills.bukkit.listener.BlockDamageListener -> gameplay.bukkit.adapter.BukkitBlockSourceFactory",
            // Clicks on an NPC start its dialogue; the marker on the entity belongs to the npc feature.
            "dialogue.bukkit.listener.NpcListener -> npc.bukkit.NpcKeys",
            // Pure presentation helpers without a port.
            "notification.bukkit.listener.NotificationListener -> questui.bukkit.menu.QuestDisplayNameResolver",
            "questui.bukkit.menu.journal.QuestJournalService"
                    + " -> campaign.application.service.CampaignGuidancePresenter");

    @ArchTest
    static void otherFeaturesShouldOnlyUseThePublicSurface(JavaClasses classes) {
        assertThat(classes.stream()
                .filter(type -> !Features.isWiring(type))
                .flatMap(type -> Features.dependenciesOf(type, FeatureBoundaryRulesTest::reachesForeignInternals))
                .distinct())
                .as("accesses to services, outbound ports or adapters of another feature")
                .containsExactlyInAnyOrderElementsOf(ALLOWED);
    }

    private static boolean reachesForeignInternals(JavaClass type, JavaClass target) {
        return !Features.featureOf(type).equals(Features.featureOf(target))
                && !Features.isShared(target)
                && INTERNALS.matcher(Features.nameOf(target)).matches()
                && !type.isAssignableTo(target.getName());
    }
}
