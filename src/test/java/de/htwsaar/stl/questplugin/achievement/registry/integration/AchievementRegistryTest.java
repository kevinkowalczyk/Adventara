package de.htwsaar.stl.questplugin.achievement.registry.integration;

import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.achievement.model.Achievement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementType;
import de.htwsaar.stl.questplugin.achievement.registry.AchievementRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Collection;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
class AchievementRegistryTest {

    @Autowired
    private AchievementRegistry registry;

    @Test
    void shouldReturnAchievementWhenAchievementExist() {
        Optional<Achievement> result =
                registry.getAchievement(AchievementType.WOODCUTTING_MASTER);

        assertThat(result)
                .isPresent();
    }

    @Test
    void shouldReturnEmptyWhenAchievementDoesNotExist() {
        Optional<Achievement> result =
                registry.getAchievement(AchievementType.QUEST_HUNTER);

        assertThat(result)
                .isNotPresent();
    }

    @Test
    void shouldReturnAllAchievements() {
        Collection<Achievement> achievements =
                registry.getAllAchievements();

        assertThat(achievements)
                .isNotEmpty();

        assertThat(achievements)
                .hasSize(2);
    }
}
