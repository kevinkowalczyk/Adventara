package de.htwsaar.stl.adventara.achievement.infrastructure.definition.loader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.AchievementRank;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.config.AchievementDefinitionConfig;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.exception.AchievementValidationException;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.loader.exceptions.AchievementException;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.mapper.AchievementConfigMapper;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.parser.AchievementParser;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.parser.YamlAchievementParserImpl;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.validator.AchievementConfigValidator;
import de.htwsaar.stl.adventara.achievement.infrastructure.requirement.CompletedFightingQuestsProvider;
import de.htwsaar.stl.adventara.achievement.infrastructure.requirement.CompletedWoodQuestsProvider;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

public class AchievementLoaderTest {

    AchievementParser parser = new YamlAchievementParserImpl();
    AchievementConfigValidator validator = new AchievementConfigValidator(
            mock(QuestService.class), mock(CampaignRepository.class), List.of(
                    new CompletedWoodQuestsProvider(mock(QuestStatusService.class),
                            mock(QuestService.class)),
                    new CompletedFightingQuestsProvider(mock(QuestStatusService.class),
                            mock(QuestService.class))));
    AchievementLoader loader = new YamlAchievementLoaderImpl(parser, validator,
            new AchievementConfigMapper(), Path.of("src/test/resources"));

    @Test
    public void loadingAchievements_ShouldReturnEmptyOptional_WhenAchievementDoesntExist() {
        assertThat(loader.loadAchievement("QUEST_HUNTER"))
                .isEqualTo(Optional.empty());
    }

    @Test
    public void loadingAchievements_ShouldThrow_WhenFileDoesntExist() {
        loader = new YamlAchievementLoaderImpl(parser, validator, new AchievementConfigMapper(),
                Path.of("src/test"));

        assertThatThrownBy(() ->
                        loader.loadAllAchievements()
                ).isInstanceOf(AchievementException.class);
    }

    @Test
    public void loadingAchievements_ShouldReturnCorrectValues() {
        Map<String, Achievement> achievementMap = loader.loadAllAchievements();

        Achievement achievement = new Achievement("Woodcutting Master",
                "You completed 5 wood related quests", AchievementRank.BEGINNER,
                new AchievementRequirement(AchievementRequirementType.WOOD_QUEST_COMPLETED, 5));

        assertThat(achievementMap.get("WOODCUTTING_MASTER"))
                .usingRecursiveComparison()
                .isEqualTo(achievement);
    }

    @Test
    void loadAll_ShouldNeverMapDomainObjectsWhenValidationFails() {
        var raw = new AchievementFileConfig();
        raw.setAchievements(Map.of("broken", new AchievementDefinitionConfig()));
        var rawParser = mock(AchievementParser.class);
        when(rawParser.parse(any())).thenReturn(raw);
        var mapper = mock(AchievementConfigMapper.class);
        var invalidLoader = new YamlAchievementLoaderImpl(rawParser, validator, mapper,
                Path.of("src/test/resources"));

        assertThatThrownBy(invalidLoader::loadAllAchievements)
                .isInstanceOf(AchievementValidationException.class)
                .hasMessageContaining("broken.title")
                .hasMessageContaining("broken.requirement");
        verifyNoInteractions(mapper);
    }
}
