package io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;

import io.github.kevinkowalczyk.adventara.exploration.application.service.DiscoveredStructureQueryService;
import io.github.kevinkowalczyk.adventara.skills.application.service.SkillQueryService;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.CampaignRequirements;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.SkillRequirements;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.StructureRequirements;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignStateQueryService;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignStateStore;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.PlayerDiscoveryCache;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AchievementSourcesTest {

    @Nested
    class SkillLevel {

        @Test
        void readsAnExistingLevelWithoutPersistingAnotherCounter() {
            // Arrange
            UUID player = UUID.randomUUID();
            SkillCache skills = mock(SkillCache.class);
            when(skills.getSkill(player, SkillType.MINING)).thenReturn(Optional.of(new Skill(12, 0,
                    SkillType.MINING)));
            var provider = new SkillLevelProvider(new SkillQueryService(skills, level -> 0L));

            // Act
            long progress = provider.getProgress(player,
                    new SkillRequirements.Level(SkillType.MINING, 10).progressKey());

            // Assert
            assertThat(progress).isEqualTo(12);
        }
    }

    @Nested
    class Discoveries {

        @Test
        void deduplicatesPerWorldAndAllowsTheSameStructureKeyInOtherWorlds() {
            // Arrange
            UUID player = UUID.randomUUID();
            WorldId firstWorld = WorldId.of(UUID.randomUUID());
            WorldId secondWorld = WorldId.of(UUID.randomUUID());
            var discoveries = new PlayerDiscoveryCache(new io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache());
            var village = new StructureDiscovery(StructureType.VILLAGE, 42);
            discoveries.add(player, firstWorld, village);
            discoveries.add(player, firstWorld, village);
            discoveries.add(player, secondWorld, village);
            discoveries.add(player, firstWorld, new StructureDiscovery(StructureType.ANCIENT_CITY, 77));
            var provider = new DiscoveredStructuresProvider(new DiscoveredStructureQueryService(discoveries));

            // Act
            long villages = provider.getProgress(player,
                    new StructureRequirements.OfType(StructureType.VILLAGE, 2).progressKey());
            long discovered = provider.getProgress(player,
                    new StructureRequirements.Discovered(3).progressKey());

            // Assert
            assertThat(villages).isEqualTo(2);
            assertThat(discovered).isEqualTo(3);
        }
    }

    @Nested
    class Campaigns {

        @Test
        void supportsTotalAndSpecificIdsFromCanonicalStatuses() {
            // Arrange
            UUID player = UUID.randomUUID();
            var store = new InMemoryCampaignStateStore();
            store.putAll(new PlayerCampaignStatuses(player, Map.of(CampaignId.of("first"), CampaignStatus.COMPLETED, CampaignId.of("second"),
                    CampaignStatus.IN_PROGRESS)));
            var provider = new CompletedCampaignsProvider(new CampaignStateQueryService(store));

            // Act
            long total = provider.getProgress(player,
                    new CampaignRequirements.Completed(1).progressKey());
            long specific = provider.getProgress(player,
                    new CampaignRequirements.SpecificCampaign(
                            new AchievementTarget.CampaignId("second"))
                            .progressKey());

            // Assert
            assertThat(total).isEqualTo(1);
            assertThat(specific).isZero();
        }
    }
}
