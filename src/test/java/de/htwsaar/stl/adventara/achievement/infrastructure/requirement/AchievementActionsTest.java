package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCacheImpl;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import de.htwsaar.stl.adventara.achievement.infrastructure.service.*;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.events.progress.*;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AchievementActionsTest {
    @Test
    void validActions_ShouldShareStatisticsAndUnlockIndependentThresholds() {
        UUID player = UUID.randomUUID();
        var cache = new AchievementCacheImpl();
        var registry = new AchievementRegistry(Map.of(
                "first", definition(2), "second", definition(3)));
        var requirements = new AchievementRequirementService(List.of(
                new BrokenBlocksProvider(cache), new KilledEntitiesProvider(cache)), registry);
        var bus = new EventBus();
        var service = new AchievementServiceImpl(cache, registry, requirements, Clock.systemUTC(), new PlayerDataCacheImpl(), bus);
        var listener = new AchievementProgressListener(service, bus);
        listener.init();
        service.completeLoad(player);

        bus.post(new BlockBrokenEvent(player, Optional.empty(), Optional.empty()));
        bus.post(new EntityKillEvent(null, Optional.of(QuestTargetType.GOBLIN), Optional.empty()));
        var eligible = new BlockBrokenEvent(player, Optional.of(QuestTargetType.WOOD), Optional.empty());
        bus.post(eligible);
        bus.post(eligible);
        assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("first");
        bus.post(eligible);

        assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("first", "second");
        assertThat(cache.snapshot(player).statistics()).containsEntry(
                new AchievementStatisticKey(AchievementRequirementType.BLOCK_BROKEN, "WOOD"), 3L);
        assertThat(requirements.getProgress(player,
                new AchievementRequirement(AchievementRequirementType.BLOCK_BROKEN, "WOOD", 100))).isEqualTo(3);
        listener.destroy();
    }

    @Test
    void providers_ShouldRejectDuplicateOrMissingRegistrationsAtStartup() {
        var registry = new AchievementRegistry(Map.of("first", definition(2)));
        var provider = new BrokenBlocksProvider(new AchievementCacheImpl());
        assertThatThrownBy(() -> new AchievementRequirementService(List.of(provider, provider), registry))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Duplicate").hasMessageContaining("BLOCK_BROKEN");
        assertThatThrownBy(() -> new AchievementRequirementService(List.of(), registry))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("first").hasMessageContaining("BLOCK_BROKEN");
    }

    @Test
    void providers_ShouldApplyProviderSpecificValidationBeforeStartup() {
        var provider = new AchievementRequirementProvider() {
            @Override public AchievementRequirementType getSupportedType() { return AchievementRequirementType.BLOCK_BROKEN; }
            @Override public int getProgress(UUID player, AchievementRequirement requirement) { return 0; }
            @Override public void validateRequirement(AchievementRequirement requirement) {
                throw new IllegalArgumentException("target is not available in this source");
            }
        };
        var registry = new AchievementRegistry(Map.of("first", definition(2)));

        assertThatThrownBy(() -> new AchievementRequirementService(List.of(provider), registry))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("first.requirement")
                .hasMessageContaining("target is not available");
    }

    private Achievement definition(int amount) {
        return new Achievement("Wood", "Break wood", AchievementRank.BRONZE,
                new AchievementRequirement(AchievementRequirementType.BLOCK_BROKEN, "WOOD", amount));
    }
}
