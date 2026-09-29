package de.htwsaar.stl.adventara.achievement.infrastructure.definition.parser;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.error.YAMLException;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class AchievementParserTest {

    AchievementParser parser = new YamlAchievementParserImpl();

    @Test
    void parse_ShouldParseAchievementType() {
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

        Map<AchievementType, Achievement> result =
                parser.parse(stringToStream(achievements));

        assertThat(result)
                .containsKey(AchievementType.WOODCUTTING_MASTER);
    }

    @Test
    public void parse_ShouldLoadMultipleAchievements_WhenValid() {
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

        assertThat(achievementMap)
                .containsOnlyKeys(
                        AchievementType.WOODCUTTING_MASTER,
                        AchievementType.MONSTER_HUNTER
                );
    }

    @Test
    void parse_ShouldThrowException_WhenYamlIsInvalid() {
        String invalidYaml =
                """
                achievements:
                  WOODCUTTING_MASTER:
                    title: "Woodcutting Master"
                    rank: INVALID_RANK
                """;

        assertThatThrownBy(() ->
                parser.parse(stringToStream(invalidYaml))
        ).isInstanceOf(YAMLException.class);
    }


    @Test
    public void loadingAchievements_ShouldReturnEmptyMap_WhenNoAchievements() {
        Map<AchievementType, Achievement> achievementMap = parser.parse(stringToStream(""));

        assertThat(achievementMap).isEmpty();
    }

    private InputStream stringToStream(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }
}