package io.github.kevinkowalczyk.adventara.achievement.domain.registry.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.achievement.AchievementSourceFixtures;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.loader.YamlAchievementLoaderImpl;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.mapper.AchievementConfigMapper;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.parser.YamlAchievementParserImpl;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.validator.AchievementConfigValidator;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.registry.AchievementRegistry;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement.CompletedFightingQuestsProvider;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement.CompletedWoodQuestsProvider;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** The registry built from the real achievements.yml test catalogue, wired by hand without Spring. */
class AchievementRegistryTest {

    private final AchievementRegistry registry = new AchievementRegistry(loadTestCatalogue());

    @Nested
    class GetAchievement {

        @Test
        void returnsTheAchievementWhenItExists() {
            // Act
            Optional<Achievement> result = registry.getAchievement("WOODCUTTING_MASTER");

            // Assert
            assertThat(result).isPresent();
        }

        @Test
        void returnsEmptyWhenTheAchievementDoesNotExist() {
            // Act
            Optional<Achievement> result = registry.getAchievement("QUEST_HUNTER");

            // Assert
            assertThat(result).isNotPresent();
        }
    }

    @Nested
    class GetAllAchievements {

        @Test
        void returnsEveryAchievementOfTheCatalogue() {
            // Act
            Collection<Achievement> achievements = registry.getAllAchievements();

            // Assert
            assertThat(achievements).isNotEmpty();
            assertThat(achievements).hasSize(2);
        }
    }

    private static Map<String, Achievement> loadTestCatalogue() {
        AchievementConfigValidator validator = new AchievementConfigValidator(
                mock(QuestCatalogQuery.class),
                mock(CampaignRepository.class),
                List.of(
                        new CompletedWoodQuestsProvider(
                                mock(QuestStatusQuery.class), mock(QuestCatalogQuery.class)),
                        new CompletedFightingQuestsProvider(
                                mock(QuestStatusQuery.class), mock(QuestCatalogQuery.class))),
                AchievementSourceFixtures.catalog());
        return new YamlAchievementLoaderImpl(
                new YamlAchievementParserImpl(),
                validator,
                new AchievementConfigMapper(),
                Path.of("src/test/resources")).loadAllAchievements();
    }
}
