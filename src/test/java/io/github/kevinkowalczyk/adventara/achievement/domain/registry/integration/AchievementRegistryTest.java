package io.github.kevinkowalczyk.adventara.achievement.domain.registry.integration;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.TestConfig;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.registry.AchievementRegistry;
import java.util.Collection;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
class AchievementRegistryTest {

    @Autowired
    private AchievementRegistry registry;

    @Test
    void shouldReturnAchievementWhenAchievementExist() {
        Optional<Achievement> result =
                registry.getAchievement("WOODCUTTING_MASTER");

        assertThat(result)
                .isPresent();
    }

    @Test
    void shouldReturnEmptyWhenAchievementDoesNotExist() {
        Optional<Achievement> result =
                registry.getAchievement("QUEST_HUNTER");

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
