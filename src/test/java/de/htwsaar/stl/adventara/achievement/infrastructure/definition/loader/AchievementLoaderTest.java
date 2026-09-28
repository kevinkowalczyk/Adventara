package de.htwsaar.stl.adventara.achievement.infrastructure.definition.loader;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.loader.exceptions.AchievementException;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.parser.AchievementParser;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.parser.YamlAchievementParserImpl;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class AchievementLoaderTest {

    AchievementParser parser = new YamlAchievementParserImpl();
    AchievementLoader loader = new YamlAchievementLoaderImpl(parser, Path.of("src/test/resources"));

    @Test
    public void loadingAchievements_ShouldReturnEmptyOptional_WhenAchievementDoesntExist() {
        assertThat(loader.loadAchievement(AchievementType.QUEST_HUNTER))
                .isEqualTo(Optional.empty());
    }

    @Test
    public void loadingAchievements_ShouldThrow_WhenFileDoesntExist() {
        loader = new YamlAchievementLoaderImpl(parser, Path.of("src/test"));

        assertThatThrownBy(() ->
                        loader.loadAllAchievements()
                ).isInstanceOf(AchievementException.class);
    }

    @Test
    public void loadingAchievements_ShouldReturnCorrectValues() {
        Map<AchievementType, Achievement> achievementMap = loader.loadAllAchievements();

        Achievement achievement = new Achievement();
        achievement.setTitle("Woodcutting Master");
        achievement.setDescription("You completed 5 wood related quests");
        achievement.setRank(AchievementRank.BEGINNER);

        AchievementRequirement requirement = new AchievementRequirement();
        requirement.setType(AchievementRequirementType.WOOD_QUEST_COMPLETED);
        requirement.setAmount(5);

        achievement.setRequirement(requirement);

        assertThat(achievementMap.get(AchievementType.WOODCUTTING_MASTER))
                .usingRecursiveComparison()
                .isEqualTo(achievement);
    }
}