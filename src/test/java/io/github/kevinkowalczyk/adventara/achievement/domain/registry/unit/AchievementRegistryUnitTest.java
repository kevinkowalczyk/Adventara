package io.github.kevinkowalczyk.adventara.achievement.domain.registry.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.QuestRequirements;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.loader.AchievementLoader;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.registry.AchievementRegistry;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class AchievementRegistryUnitTest {

    @Mock
    private AchievementLoader loader;

    private AchievementRegistry registry;

    @BeforeEach
    void setUp() {
        Achievement woodcuttingMaster = new Achievement(
                "Woodcutting Master", "Master the art of woodcutting",
                AchievementRank.GOLD, new QuestRequirements.Wood(5));

        when(loader.loadAllAchievements())
                .thenReturn(Map.of(
                        "WOODCUTTING_MASTER",
                        woodcuttingMaster
                ));

        registry = new AchievementRegistry(loader.loadAllAchievements());
    }

    @Nested
    class Lookup {

        @Test
        void returnsAchievementByType() {
            // Act
            Optional<Achievement> result =
                    registry.getAchievement(
                            "WOODCUTTING_MASTER"
                    );

            // Assert
            assertThat(result)
                    .isPresent();

            assertThat(result.orElseThrow().title())
                    .isEqualTo("Woodcutting Master");
        }

        @Test
        void returnsEmptyWhenAchievementDoesNotExist() {
            // Act
            Optional<Achievement> result =
                    registry.getAchievement(
                            "QUEST_HUNTER"
                    );

            // Assert
            assertThat(result)
                    .isEmpty();
        }
    }

    @Nested
    class GetAllAchievements {

        @Test
        void returnsAllLoadedAchievements() {
            // Act
            Collection<Achievement> result =
                    registry.getAllAchievements();

            // Assert
            assertThat(result)
                    .hasSize(1);

            assertThat(result)
                    .extracting(Achievement::title)
                    .containsExactly("Woodcutting Master");
        }
    }

    @Nested
    class Loading {

        @Test
        void loadsAchievementsFromLoader() {
            // Assert
            verify(loader).loadAllAchievements();
        }
    }

    @Nested
    class Indexes {

        @Test
        void protectFromCallerMutationAndSortByStableId() {
            // Arrange
            var requirement = new QuestRequirements.Completed(5);
            var parent = new Achievement(
                    "Same title", "Complete quests", AchievementRank.BRONZE, requirement);
            var child = new Achievement("Same title", "Complete quests", "Quests",
                    AchievementRank.BRONZE, 0, requirement, Set.of("a"));
            var definitions = new HashMap<String, Achievement>();
            definitions.put("b", child);
            definitions.put("a", parent);
            var registry = new AchievementRegistry(definitions);
            definitions.clear();

            // Assert
            assertThat(registry.getIds()).containsExactly("a", "b");
            assertThatThrownBy(() -> registry.dependentsOf("a").clear())
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> registry.getIds().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThat(registry.dependentsOf("a")).containsExactly("b");
        }
    }
}
