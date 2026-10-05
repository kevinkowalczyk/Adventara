package de.htwsaar.stl.adventara.achievement.infrastructure.service;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCacheImpl;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import de.htwsaar.stl.adventara.achievement.infrastructure.requirement.*;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AchievementLoadReconciliationTest {
    @Test
    void sourceEventsDuringLoad_ShouldMergeByIdentityWithAnOlderLoadedSnapshot() {
        UUID player = UUID.randomUUID();
        var cache = new AchievementCacheImpl();
        var registry = new AchievementRegistry(Map.of("quests",
                new Achievement("Quests", "Complete three quests", AchievementRank.BRONZE,
                        new AchievementRequirement(AchievementRequirementType.QUEST_COMPLETED, 3))));
        QuestStatusService statuses = mock(QuestStatusService.class);
        when(statuses.getQuestsWithStatus(player, QuestStatus.COMPLETED)).thenReturn(Set.of("stored", "overlap"));
        var requirements = new AchievementRequirementService(List.of(new CompletedQuestsProvider(statuses, mock(de.htwsaar.stl.adventara.quest.domain.service.QuestService.class))), registry);
        var service = new AchievementServiceImpl(cache, registry, requirements, Clock.systemUTC(), new PlayerDataCacheImpl(), new EventBus());

        service.observeSource(player, AchievementRequirementType.QUEST_COMPLETED, "overlap", "overlap", 1);
        service.observeSource(player, AchievementRequirementType.QUEST_COMPLETED, "new", "new", 1);
        service.observeSource(player, AchievementRequirementType.QUEST_COMPLETED, "new", "new", 1);
        cache.replace(player, AchievementSnapshot.empty());
        service.completeLoad(player);

        assertThat(service.getProgress(player, "quests")).isEqualTo(3);
        assertThat(cache.snapshot(player).unlocks()).containsKey("quests");
        assertThat(cache.snapshot(player).statistics()).isEmpty();
        verify(statuses, never()).updateStatus(any(), any(), any());
    }
}
