package de.htwsaar.stl.questplugin.achievement.loader;

import de.htwsaar.stl.questplugin.achievement.model.*;
import de.htwsaar.stl.questplugin.achievement.parser.AchievementParser;
import de.htwsaar.stl.questplugin.achievement.parser.YamlAchievementParserImpl;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class AchievementLoaderTest {

    AchievementParser parser = new YamlAchievementParserImpl();
    AchievementLoader loader = new YamlAchievementLoaderImpl(parser, Path.of("src/test/resources"));

    @Test
    public void loadingAchievements_ShouldReturnNull_WhenAchievementDoesntExist() {
        Map<AchievementType, Achievement> achievementMap = loader.loadAllAchievements();

        assertThat(achievementMap.get(AchievementType.QUEST_HUNTER))
                .isEqualTo(null);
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