package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.InvalidDefinitionException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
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
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class AchievementLoaderTest {

    @TempDir
    Path dataFolder;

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
        void returnsNoAchievementsForAMissingFile() {
            // Act
            Map<String, Achievement> achievements = loaderFor(dataFolder).loadAllAchievements();

            // Assert
            assertThat(achievements).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "# nothing here yet", "achievements:", "achievements: {}"})
        void returnsNoAchievementsForAFileWithoutDefinitions(String content) throws IOException {
            // Arrange
            Files.writeString(dataFolder.resolve("achievements.yml"), content);

            // Act
            Map<String, Achievement> achievements = loaderFor(dataFolder).loadAllAchievements();

            // Assert
            assertThat(achievements).isEmpty();
        }

        @Test
        void throwsForBrokenYaml() throws IOException {
            // Arrange
            Files.writeString(dataFolder.resolve("achievements.yml"), "achievements: [unclosed");

            // Act & Assert
            assertThatThrownBy(() -> loaderFor(dataFolder).loadAllAchievements())
                    .isInstanceOf(DefinitionParseException.class).hasMessageContaining("achievements.yml");
        }

        @Test
        void throwsWhenTheFileCannotBeRead() throws IOException {
            // Arrange
            Files.createDirectory(dataFolder.resolve("achievements.yml"));

            // Act
            Throwable thrown = catchThrowable(() -> loaderFor(dataFolder).loadAllAchievements());

            // Assert
            assertThat(thrown).isInstanceOfAny(AchievementException.class, DefinitionParseException.class);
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
                    .isInstanceOf(InvalidDefinitionException.class)
                    .hasMessageContaining("achievements.yml: ").hasMessageContaining("broken.title")
                    .hasMessageContaining("broken.requirement");
            verifyNoInteractions(mapper);
        }
    }

    private AchievementLoader loaderFor(Path folder) {
        return new YamlAchievementLoaderImpl(parser, validator, new AchievementConfigMapper(), folder);
    }
}
