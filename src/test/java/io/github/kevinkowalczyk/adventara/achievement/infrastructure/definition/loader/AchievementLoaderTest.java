package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.loader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.achievement.AchievementSourceFixtures;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.QuestRequirements;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementDefinitionConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.exception.AchievementValidationException;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.loader.exceptions.AchievementException;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.mapper.AchievementConfigMapper;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.parser.AchievementParser;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.parser.YamlAchievementParserImpl;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.validator.AchievementConfigValidator;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement.CompletedFightingQuestsProvider;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement.CompletedWoodQuestsProvider;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class AchievementLoaderTest {

    AchievementParser parser = new YamlAchievementParserImpl();
    AchievementConfigValidator validator = new AchievementConfigValidator(
            mock(QuestCatalogQuery.class), mock(CampaignRepository.class), List.of(
                    new CompletedWoodQuestsProvider(mock(QuestStatusQuery.class),
                            mock(QuestCatalogQuery.class)),
                    new CompletedFightingQuestsProvider(mock(QuestStatusQuery.class),
                            mock(QuestCatalogQuery.class))), AchievementSourceFixtures.catalog());
    AchievementLoader loader = new YamlAchievementLoaderImpl(parser, validator,
            new AchievementConfigMapper(), Path.of("src/test/resources"));

    @Nested
    class Load {

        @Test
        public void returnsEmptyOptionalWhenAchievementDoesntExist() {
            // Act
            Optional<Achievement> achievement = loader.loadAchievement("QUEST_HUNTER");

            // Assert
            assertThat(achievement)
                    .isEqualTo(Optional.empty());
        }

        @Test
        public void throwsWhenFileDoesntExist() {
            // Arrange
            loader = new YamlAchievementLoaderImpl(parser, validator, new AchievementConfigMapper(),
                    Path.of("src/test"));

            // Act & Assert
            assertThatThrownBy(() ->
                            loader.loadAllAchievements()
                    ).isInstanceOf(AchievementException.class);
        }

        @Test
        public void returnsCorrectValues() {
            // Arrange
            Achievement achievement = new Achievement("Woodcutting Master",
                    "You completed 5 wood related quests", AchievementRank.BEGINNER,
                    new QuestRequirements.Wood(5));

            // Act
            Map<String, Achievement> achievementMap = loader.loadAllAchievements();

            // Assert
            assertThat(achievementMap.get("WOODCUTTING_MASTER"))
                    .usingRecursiveComparison()
                    .isEqualTo(achievement);
        }

        @Test
        void neverMapsDomainObjectsWhenValidationFails() {
            // Arrange
            var raw = new AchievementFileConfig();
            raw.setAchievements(Map.of("broken", new AchievementDefinitionConfig()));
            var rawParser = mock(AchievementParser.class);
            when(rawParser.parse(any())).thenReturn(raw);
            var mapper = mock(AchievementConfigMapper.class);
            var invalidLoader = new YamlAchievementLoaderImpl(rawParser, validator, mapper,
                    Path.of("src/test/resources"));

            // Act & Assert
            assertThatThrownBy(invalidLoader::loadAllAchievements)
                    .isInstanceOf(AchievementValidationException.class)
                    .hasMessageContaining("broken.title")
                    .hasMessageContaining("broken.requirement");
            verifyNoInteractions(mapper);
        }
    }
}
