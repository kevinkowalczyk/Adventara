package de.htwsaar.stl.questplugin.achievement.parser;

import de.htwsaar.stl.questplugin.achievement.model.*;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class AchievementParserTest {

    AchievementParser parser = new YamlAchievementParserImpl();

    @Test
    public void loadingAchievement_ShouldReturnCorrectValues_WhenValid() {
        String achievements =
                """
                        achievements:
                          WOODCUTTING_MASTER:
                            title: "Woodcutting Master"
                            description: "You completed 5 wood related quests"
                            rank: BEGINNER
                            requirement:
                              type: WOOD_QUEST_COMPLETED
                              amount: 5
                """;

        Map<AchievementType, Achievement> achievementMap = parser.parse(stringToStream(achievements));

        assertThat(achievementMap.size()).isEqualTo(1);

        assertThat(achievementMap.get(AchievementType.WOODCUTTING_MASTER)
                .getTitle())
                .isEqualTo("Woodcutting Master");
    }

    @Test
    public void loadingAchievements_ShouldLoadCorrect_WhenValid() {
        String achievements =
                """
                        achievements:
                          WOODCUTTING_MASTER:
                            title: "Woodcutting Master"
                            description: "You completed 5 wood related quests"
                            rank: BEGINNER
                            requirement:
                              type: WOOD_QUEST_COMPLETED
                              amount: 5
                        
                          MONSTER_HUNTER:
                            title: "Monster Hunter"
                            description: "You completed 5 fighting quests"
                            rank: SILVER
                            requirement:
                              type: FIGHTING_QUEST_COMPLETED
                              amount: 5
               \s""";

        Map<AchievementType, Achievement> achievementMap = parser.parse(stringToStream(achievements));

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

    private InputStream stringToStream(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }
}