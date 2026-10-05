package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.CompletedCampaignRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.CompletedCampaignsRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.DiscoveredStructureTypeRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.DiscoveredStructuresRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.SkillLevelRequirement;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.CampaignCache;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureDiscovery;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.PlayerDiscoveryCacheImpl;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCache;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AchievementSourcesTest {
    @Test
    void skillLevel_ShouldReadAnExistingLevelWithoutPersistingAnotherCounter() {
        UUID player = UUID.randomUUID();
        SkillCache skills = mock(SkillCache.class);
        when(skills.getSkill(player, SkillType.MINING)).thenReturn(Optional.of(new Skill(12, 0,
                SkillType.MINING)));
        var provider = new SkillLevelProvider(skills);
        assertThat(provider.getProgress(player,
                new SkillLevelRequirement(SkillType.MINING, 10).progressKey())).isEqualTo(12);
    }

    @Test
    void discoveries_ShouldDeduplicatePerWorldAndAllowTheSameStructureKeyInOtherWorlds() {
        UUID player = UUID.randomUUID();
        UUID firstWorld = UUID.randomUUID();
        UUID secondWorld = UUID.randomUUID();
        var discoveries = new PlayerDiscoveryCacheImpl();
        var village = new StructureDiscovery(StructureType.VILLAGE, 42);
        discoveries.add(player, firstWorld, village);
        discoveries.add(player, firstWorld, village);
        discoveries.add(player, secondWorld, village);
        discoveries.add(player, firstWorld, new StructureDiscovery(StructureType.ANCIENT_CITY, 77));
        var provider = new DiscoveredStructuresProvider(discoveries);

        assertThat(provider.getProgress(player,
                new DiscoveredStructureTypeRequirement(StructureType.VILLAGE, 2)
                        .progressKey())).isEqualTo(2);
        assertThat(provider.getProgress(player,
                new DiscoveredStructuresRequirement(3).progressKey())).isEqualTo(3);
    }

    @Test
    void campaigns_ShouldSupportTotalAndSpecificIdsFromCanonicalStatuses() {
        UUID player = UUID.randomUUID();
        CampaignCache cache = mock(CampaignCache.class);
        when(cache.getAll(player)).thenReturn(Map.of("first", CampaignStatus.COMPLETED, "second",
                CampaignStatus.IN_PROGRESS));
        var provider = new CompletedCampaignsProvider(cache);

        assertThat(provider.getProgress(player,
                new CompletedCampaignsRequirement(1).progressKey())).isEqualTo(1);
        assertThat(provider.getProgress(player,
                new CompletedCampaignRequirement(new AchievementTarget.CampaignId("second"))
                        .progressKey())).isZero();
    }
}
