package io.github.kevinkowalczyk.adventara.achievement.application.service;

import io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement.KilledEntitiesProvider;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement.BrokenBlocksProvider;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.ActionStatisticType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.BlockRequirements;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.AchievementCacheImpl;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementDefinitionSource;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementStateStore;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.registry.AchievementRegistry;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.listener.AchievementProgressListener;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCacheImpl;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.EntityKillEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.Test;

class AchievementActionsTest {
    @Test
    void validActions_ShouldShareStatisticsAndUnlockIndependentThresholds() {
        UUID player = UUID.randomUUID();
        var cache = new AchievementCacheImpl(new PlayerDataCacheImpl());
        var registry = new AchievementRegistry(Map.of(
                "first", definition(2), "second", definition(3)));
        var sources = new AchievementSourceProgress(List.of(
                new BrokenBlocksProvider(cache), new KilledEntitiesProvider(cache)));
        var bus = new EventBus();
        var service = new AchievementProgressService(cache, registry, sources, Clock.systemUTC(),
                new GreenrobotDomainEventPublisher(bus));
        var listener = new AchievementProgressListener(mock(DomainEventSubscriptions.class), service,
                mock(QuestCatalogQuery.class));
        bus.register(listener);
        service.completeLoad(player);

        var eligible = new BlockBrokenEvent(player, new BlockSource(BlockKey.minecraft("oak_log"), true, false));
        bus.post(eligible);
        bus.post(eligible);
        assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("first");
        bus.post(eligible);

        assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("first", "second");
        assertThat(cache.snapshot(player).statistics()).containsEntry(
                new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                        new AchievementTarget.Block(BlockKey.minecraft("oak_log"))), 3L);
        assertThat(sources.getProgress(player,
                new BlockRequirements.OfType(
                        new AchievementTarget.Block(BlockKey.minecraft("oak_log")), 100)
                        .progressKey())).isEqualTo(3);
        bus.unregister(listener);
    }

    @Test
    void providers_ShouldRejectDuplicateRegistrations() {
        var provider = new BrokenBlocksProvider(new AchievementCacheImpl(new PlayerDataCacheImpl()));
        assertThatThrownBy(() -> new AchievementSourceProgress(List.of(provider, provider)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Duplicate").hasMessageContaining("BLOCK_BROKEN");
    }

    private Achievement definition(int amount) {
        return new Achievement("Wood", "Break wood", AchievementRank.BRONZE,
                new BlockRequirements.OfType(
                        new AchievementTarget.Block(BlockKey.minecraft("oak_log")), amount));
    }
}
