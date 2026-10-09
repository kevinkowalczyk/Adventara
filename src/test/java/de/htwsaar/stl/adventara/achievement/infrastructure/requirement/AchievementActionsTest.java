package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.AchievementRank;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.ActionStatisticType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.BlockRequirements;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCacheImpl;
import de.htwsaar.stl.adventara.achievement.infrastructure.evaluation.AchievementEvaluator;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import de.htwsaar.stl.adventara.achievement.infrastructure.service.AchievementProgressListener;
import de.htwsaar.stl.adventara.achievement.infrastructure.service.AchievementServiceImpl;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.events.progress.BlockBrokenEvent;
import de.htwsaar.stl.adventara.quest.domain.events.progress.EntityKillEvent;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AchievementActionsTest {
    @Test
    void validActions_ShouldShareStatisticsAndUnlockIndependentThresholds() {
        UUID player = UUID.randomUUID();
        var cache = new AchievementCacheImpl();
        var registry = new AchievementRegistry(Map.of(
                "first", definition(2), "second", definition(3)));
        var requirements = new AchievementRequirementService(List.of(
                new BrokenBlocksProvider(cache), new KilledEntitiesProvider(cache)));
        var bus = new EventBus();
        var service = new AchievementServiceImpl(cache, registry, requirements, Clock.systemUTC(),
                new PlayerDataCacheImpl(), bus, new AchievementEvaluator(registry));
        var listener = new AchievementProgressListener(service, bus);
        listener.init();
        service.completeLoad(player);

        bus.post(new BlockBrokenEvent(player, Optional.empty(), Optional.empty()));
        bus.post(new EntityKillEvent(null, Optional.of(QuestTargetType.GOBLIN), Optional.empty(),
                    new WorldPosition("world", 0, 0)));
        var eligible = new BlockBrokenEvent(player, Optional.of(QuestTargetType.WOOD),
                Optional.empty());
        bus.post(eligible);
        bus.post(eligible);
        assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("first");
        bus.post(eligible);

        assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("first", "second");
        assertThat(cache.snapshot(player).statistics()).containsEntry(
                new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                        new AchievementTarget.Block(QuestTargetType.WOOD)), 3L);
        assertThat(requirements.getProgress(player,
                new BlockRequirements.OfType(
                        new AchievementTarget.Block(QuestTargetType.WOOD), 100)
                        .progressKey())).isEqualTo(3);
        listener.destroy();
    }

    @Test
    void providers_ShouldRejectDuplicateRegistrations() {
        var provider = new BrokenBlocksProvider(new AchievementCacheImpl());
        assertThatThrownBy(() -> new AchievementRequirementService(List.of(provider, provider)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Duplicate").hasMessageContaining("BLOCK_BROKEN");
    }

    private Achievement definition(int amount) {
        return new Achievement("Wood", "Break wood", AchievementRank.BRONZE,
                new BlockRequirements.OfType(
                        new AchievementTarget.Block(QuestTargetType.WOOD), amount));
    }
}
