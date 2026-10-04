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
        assertThat(loader.loadAchievement("QUEST_HUNTER"))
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
        Map<String, Achievement> achievementMap = loader.loadAllAchievements();

        Achievement achievement = new Achievement("Woodcutting Master",
                "You completed 5 wood related quests", AchievementRank.BEGINNER,
                new AchievementRequirement(AchievementRequirementType.WOOD_QUEST_COMPLETED, 5));

        assertThat(achievementMap.get("WOODCUTTING_MASTER"))
                .usingRecursiveComparison()
                .isEqualTo(achievement);
    }
}