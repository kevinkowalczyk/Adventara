package io.github.kevinkowalczyk.adventara.achievement.application.service;

import io.github.kevinkowalczyk.adventara.achievement.infrastructure.listener.AchievementProgressListener;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.achievement.domain.events.AchievementProgressChangedEvent;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementSnapshot;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.ActionStatisticType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.ActionStatisticTarget;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.BlockRequirements;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.AchievementCache;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementDefinitionSource;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementStateStore;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.registry.AchievementRegistry;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement.BrokenBlocksProvider;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.EntityKillEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class AchievementBlockActionTest {

    private final UUID player = UUID.randomUUID();
    private final BlockKey oak = BlockKey.minecraft("oak_log");
    private final BlockTagKey logs = BlockTagKey.minecraft("logs");
    private final BlockTagKey oakLogs = BlockTagKey.minecraft("oak_logs");
    private final BlockSource source = new BlockSource(oak, Set.of(logs, oakLogs));
    private final PlayerDataCache playerData = new PlayerDataCache();
    private final AchievementCache cache = new AchievementCache(playerData);
    private final EventBus bus = new EventBus();
    private final AchievementRegistry registry = new AchievementRegistry(Map.of(
            "exact", new Achievement("Oak", "Break oak", AchievementRank.BRONZE,
                    new BlockRequirements.OfType(new AchievementTarget.Block(oak), 1)),
            "logs", new Achievement("Logs", "Break logs", AchievementRank.BRONZE,
                    new BlockRequirements.OfTag(new AchievementTarget.BlockTag(logs), 1)),
            "all", new Achievement("Blocks", "Break two blocks", AchievementRank.BRONZE,
                    new BlockRequirements.Broken(2))));
    private final AchievementSourceProgress sources =
            new AchievementSourceProgress(List.of(new BrokenBlocksProvider(cache)));
    private final AchievementProgressService service = new AchievementProgressService(cache, registry,
            sources,
            Clock.systemUTC(), new GreenrobotDomainEventPublisher(bus));

    @Nested
    class BlockAction {

        @Test
        void recordsExactAllTagsAndOneAggregateBeforeEvaluating() {
            // Arrange
            service.completeLoad(player);
            playerData.clear();
            var collected = new CollectedEvents();
            bus.register(collected);

            // Act
            service.recordBlockAction(player, source);

            // Assert
            assertThat(cache.snapshot(player).statistics()).containsExactlyInAnyOrderEntriesOf(Map.of(
                    statistic(new AchievementTarget.Block(oak)), 1L,
                    statistic(new AchievementTarget.BlockTag(logs)), 1L,
                    statistic(new AchievementTarget.BlockTag(oakLogs)), 1L,
                    statistic(AchievementTarget.All.INSTANCE), 1L));
            assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("exact", "logs");
            assertThat(collected.changed).extracting(AchievementProgressChangedEvent::achievementId)
                    .containsExactlyInAnyOrder("exact", "logs", "all");
            assertThat(progressOf(cache, registry, sources, player, "all")).isEqualTo(1);
        }

        @Test
        void countsUnmappedExactSourceAndAggregatesOnce() {
            // Arrange
            service.completeLoad(player);

            // Act
            service.recordBlockAction(player,
                    new BlockSource(BlockKey.minecraft("glass"), Set.of()));

            // Assert
            assertThat(cache.snapshot(player).statistics()).containsExactlyInAnyOrderEntriesOf(Map.of(
                    statistic(new AchievementTarget.Block(BlockKey.minecraft("glass"))), 1L,
                    statistic(AchievementTarget.All.INSTANCE), 1L));
            assertThat(cache.snapshot(player).unlocks()).isEmpty();
        }

        @Test
        void marksStatisticsDirtyForPersistenceWithoutAnUnlock() {
            // Arrange
            service.completeLoad(player);
            playerData.clear();
            assertThat(playerData.isDirty(player)).isFalse();

            // Act
            service.recordBlockAction(player,
                    new BlockSource(BlockKey.minecraft("glass"), Set.of()));

            // Assert
            assertThat(cache.snapshot(player).unlocks()).isEmpty();
            assertThat(playerData.isDirty(player)).isTrue();
            assertThat(playerData.getDirtyVersion(player)).isPositive();
            assertThat(playerData.getDirtyPlayers()).containsExactly(player);
        }
    }

    @Nested
    class DuringLoad {

        @Test
        void buffersWholeSnapshotAndReplaysOnce() {
            // Arrange
            service.recordBlockAction(player, source);

            // Assert
            assertThat(cache.snapshot(player).statistics()).isEmpty();

            // Arrange
            cache.replace(player, AchievementSnapshot.empty());

            // Act
            service.completeLoad(player);
            service.completeLoad(player);

            // Assert
            assertThat(cache.snapshot(player).statistics()).hasSize(4);
            assertThat(cache.snapshot(player).statistics().values()).containsOnly(1L);
            assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("exact", "logs");
            assertThat(progressOf(cache, registry, sources, player, "all")).isEqualTo(1);
        }
    }

    @Nested
    class KillEvent {

        @Test
        void countsPreviouslyUnmappedEnemyAndAggregatesOnce() {
            // Arrange
            service.completeLoad(player);
            var listener = new AchievementProgressListener(mock(DomainEventSubscriptions.class), service,
                    mock(QuestCatalogQuery.class));
            bus.register(listener);
            EnemyKey bat = EnemyKey.minecraft("bat");

            // Act
            bus.post(new EntityKillEvent(player, bat, new WorldPosition("world", 0, 0)));

            // Assert
            assertThat(cache.snapshot(player).statistics()).containsExactlyInAnyOrderEntriesOf(Map.of(
                    new AchievementStatisticKey(ActionStatisticType.ENTITY_KILLED,
                            new AchievementTarget.Entity(bat)), 1L,
                    new AchievementStatisticKey(ActionStatisticType.ENTITY_KILLED,
                            AchievementTarget.All.INSTANCE), 1L));
            bus.unregister(listener);
        }
    }

    /** Builds a persisted counter identity without coupling expectations to service internals. */
    private AchievementStatisticKey statistic(
            ActionStatisticTarget target) {
        return new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN, target);
    }

    public static final class CollectedEvents {
        private final List<AchievementProgressChangedEvent> changed = new ArrayList<>();

        @Subscribe
        public void onChanged(AchievementProgressChangedEvent event) {
            changed.add(event);
        }
    }

    private static int progressOf(AchievementStateStore cache, AchievementDefinitionSource registry,
            AchievementSourceProgress sources, UUID player, String id) {
        var overview = new AchievementOverviewService(cache, registry, sources);
        return overview.overview(player).entries().stream()
                .filter(entry -> entry.achievementId().equals(id))
                .findFirst().orElseThrow().progress();
    }
}
