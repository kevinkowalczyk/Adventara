package de.htwsaar.stl.adventara.achievement.infrastructure.definition.parser;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.error.YAMLException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class AchievementParserTest {

    AchievementParser parser = new YamlAchievementParserImpl();

    @Test
    void parse_ShouldParseString() {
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

        Map<String, Achievement> result =
                parser.parse(stringToStream(achievements));

        assertThat(result)
                .containsKey("WOODCUTTING_MASTER");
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

        Map<String, Achievement> achievementMap = parser.parse(stringToStream(achievements));

        Achievement achievement = new Achievement("Woodcutting Master",
                "You completed 5 wood related quests", AchievementRank.BEGINNER,
                new AchievementRequirement(AchievementRequirementType.WOOD_QUEST_COMPLETED, 5));

        assertThat(achievementMap.get("WOODCUTTING_MASTER"))
                .usingRecursiveComparison()
                .isEqualTo(achievement);

        assertThat(achievementMap)
                .containsOnlyKeys(
                        "WOODCUTTING_MASTER",
                        "MONSTER_HUNTER"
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
        Map<String, Achievement> achievementMap = parser.parse(stringToStream(""));

        assertThat(achievementMap).isEmpty();
    }

    @Test
    void parse_ShouldAcceptIndependentIdsWithSharedRequirementType() {
        var definitions = parser.parse(stringToStream("""
                achievements:
                  quest_beginner:
                    title: Quest Beginner
                    description: Complete five quests
                    rank: BRONZE
                    requirement: {type: QUEST_COMPLETED, amount: 5}
                  quest_expert:
                    title: Quest Expert
                    description: Complete twenty five quests
                    rank: GOLD
                    requirement: {type: QUEST_COMPLETED, amount: 25}
                """));

        assertThat(definitions.keySet()).containsExactly("quest_beginner", "quest_expert");
    }

    @Test
    void parse_ShouldRejectDuplicateIds() {
        assertThatThrownBy(() -> parser.parse(stringToStream("""
                achievements:
                  repeated: {title: First, description: First, rank: BRONZE, requirement: {type: QUEST_COMPLETED, amount: 5}}
                  repeated: {title: Second, description: Second, rank: GOLD, requirement: {type: QUEST_COMPLETED, amount: 25}}
                """))).isInstanceOf(YAMLException.class).hasMessageContaining("repeated");
    }

    @Test
    void parse_ShouldIdentifyInvalidThreshold() {
        assertThatThrownBy(() -> parser.parse(stringToStream("""
                achievements:
                  broken: {title: Broken, description: Broken, rank: GOLD, requirement: {type: QUEST_COMPLETED, amount: 0}}
                """))).isInstanceOf(YAMLException.class).hasMessageContaining("broken.requirement.amount");
    }

    @Test
    void parse_ShouldRejectCyclicPrerequisites() {
        assertThatThrownBy(() -> parser.parse(stringToStream("""
                achievements:
                  first: {title: First, description: First, rank: BRONZE, prerequisites: [second], requirement: {type: QUEST_COMPLETED, amount: 5}}
                  second: {title: Second, description: Second, rank: GOLD, prerequisites: [first], requirement: {type: QUEST_COMPLETED, amount: 25}}
                """))).isInstanceOf(YAMLException.class).hasMessageContaining("prerequisites").hasMessageContaining("cycle");
    }

    @Test
    void bundledExamples_ShouldCoverAllGameplaySourcesAndKeepTheLegacyMeaning() throws Exception {
        try (var input = Files.newInputStream(Path.of("src/main/resources/achievements.yml"))) {
            var definitions = parser.parse(input);
            assertThat(definitions.get("MONSTER_HUNTER").getRequirement().getType())
                    .isEqualTo(AchievementRequirementType.FIGHTING_QUEST_COMPLETED);
            assertThat(definitions.values()).extracting(definition -> definition.getRequirement().getType())
                    .contains(AchievementRequirementType.CAMPAIGN_COMPLETED, AchievementRequirementType.SKILL_LEVEL,
                            AchievementRequirementType.STRUCTURE_DISCOVERED, AchievementRequirementType.BLOCK_BROKEN,
                            AchievementRequirementType.ENTITY_KILLED);
            assertThat(definitions.get("STONE_BREAKER").getRequirement().getTarget())
                    .isEqualTo(definitions.get("STONE_EXPERT").getRequirement().getTarget());
        }
    }

    private InputStream stringToStream(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }
}
