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
            // Configuration validation checks references to quest sources.
            "achievement.infrastructure.definition.validator.AchievementConfigValidator"
                    + " -> quest.application.port.outbound.QuestSourceCatalog",
            "encounters.infrastructure.definition.validator.rules.EncounterWavesRule"
                    + " -> quest.application.port.outbound.QuestSourceCatalog",
            // The shared platform listeners capture gameplay sources and run the skill handlers.
            "bukkit.listener.BlockBreakEventPublisher -> gameplay.bukkit.adapter.BukkitBlockSourceFactory",
            "bukkit.listener.BlockBreakListener -> gameplay.bukkit.adapter.BukkitBlockSourceFactory",
            "bukkit.listener.BlockDamageListener -> gameplay.bukkit.adapter.BukkitBlockSourceFactory",
            "bukkit.listener.PlayerKillListener -> gameplay.bukkit.adapter.BukkitEnemyKeyFactory",
            "bukkit.listener.BlockBreakListener -> skills.bukkit.registries.block.BlockBreakHandlerRegistry",
            "bukkit.listener.BlockDamageListener -> skills.bukkit.registries.damage.BlockDamageHandlerRegistry",
            "bukkit.listener.EntityDamageListener -> skills.bukkit.registries.entity.DamageFeedbackService",
            "bukkit.listener.EntityDamageListener -> skills.bukkit.registries.entity.EntityDamageHandlerRegistry",
            "bukkit.listener.EntityDamageListener -> skills.bukkit.registries.entity.model.DamageContext",
            // One adapter per feature opens the NPC quest menu behind that feature's own port.
            "dialogue.bukkit.adapter.NpcQuestMenuAdapter -> quest.bukkit.menu.npc.NpcQuestMenus",
            "npc.bukkit.adapter.QuestNpcMenuAdapter -> quest.bukkit.menu.npc.NpcQuestMenus",
            // Pure presentation helpers without a port.
            "notification.bukkit.listener.NotificationListener -> quest.bukkit.menu.QuestDisplayNameResolver",
            "quest.bukkit.menu.journal.QuestJournalService"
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
