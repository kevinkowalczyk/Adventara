package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.CampaignCache;
import de.htwsaar.stl.adventara.exploration.domain.model.*;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.PlayerDiscoveryCacheImpl;
import de.htwsaar.stl.adventara.skills.domain.model.*;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCache;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AchievementSourcesTest {
    @Test
    void skillLevel_ShouldReadAnExistingLevelWithoutPersistingAnotherCounter() {
        UUID player = UUID.randomUUID();
        SkillCache skills = mock(SkillCache.class);
        when(skills.getSkill(player, SkillType.MINING)).thenReturn(Optional.of(new Skill(12, 0, SkillType.MINING)));
        var provider = new SkillLevelProvider(skills);
        assertThat(provider.getProgress(player, new AchievementRequirement(AchievementRequirementType.SKILL_LEVEL, "MINING", 10))).isEqualTo(12);
    }

    @Test
    void discoveries_ShouldDeduplicatePerWorldAndAllowTheSameStructureKeyInOtherWorlds() {
        UUID player = UUID.randomUUID(), firstWorld = UUID.randomUUID(), secondWorld = UUID.randomUUID();
        var discoveries = new PlayerDiscoveryCacheImpl();
        var village = new StructureDiscovery(StructureType.VILLAGE, 42);
        discoveries.add(player, firstWorld, village);
        discoveries.add(player, firstWorld, village);
        discoveries.add(player, secondWorld, village);
        discoveries.add(player, firstWorld, new StructureDiscovery(StructureType.ANCIENT_CITY, 77));
        var provider = new DiscoveredStructuresProvider(discoveries);

        assertThat(provider.getProgress(player, new AchievementRequirement(AchievementRequirementType.STRUCTURE_DISCOVERED, "VILLAGE", 2))).isEqualTo(2);
        assertThat(provider.getProgress(player, new AchievementRequirement(AchievementRequirementType.STRUCTURE_DISCOVERED, 3))).isEqualTo(3);
    }

    @Test
    void campaigns_ShouldSupportTotalAndSpecificIdsFromCanonicalStatuses() {
        UUID player = UUID.randomUUID();
        CampaignCache cache = mock(CampaignCache.class);
        when(cache.getAll(player)).thenReturn(Map.of("first", CampaignStatus.COMPLETED, "second", CampaignStatus.IN_PROGRESS));
        var provider = new CompletedCampaignsProvider(cache, mock(CampaignRepository.class));

        assertThat(provider.getProgress(player, new AchievementRequirement(AchievementRequirementType.CAMPAIGN_COMPLETED, 1))).isEqualTo(1);
        assertThat(provider.getProgress(player, new AchievementRequirement(AchievementRequirementType.CAMPAIGN_COMPLETED, "second", 1))).isZero();
    }
    @Test
    void specificSourceIds_ShouldBeValidatedAgainstExistingDefinitions() {
        var quests = mock(QuestService.class);
        var questProvider = new CompletedQuestsProvider(mock(QuestStatusService.class), quests);
        var campaigns = mock(CampaignRepository.class);
        var campaignProvider = new CompletedCampaignsProvider(mock(CampaignCache.class), campaigns);

        assertThatThrownBy(() -> questProvider.validateRequirement(
                new AchievementRequirement(AchievementRequirementType.QUEST_COMPLETED, "missing_quest", 1)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("missing_quest");
        assertThatThrownBy(() -> campaignProvider.validateRequirement(
                new AchievementRequirement(AchievementRequirementType.CAMPAIGN_COMPLETED, "missing_campaign", 1)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("missing_campaign");
    }
}
