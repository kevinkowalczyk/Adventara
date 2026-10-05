package de.htwsaar.stl.adventara.achievement.domain.registry.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.AchievementRank;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.loader.AchievementLoader;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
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
        Achievement woodcuttingMaster = new Achievement("Woodcutting Master", "Master the art of woodcutting",
                AchievementRank.GOLD, new AchievementRequirement(
                AchievementRequirementType.WOOD_QUEST_COMPLETED, 5));

        when(loader.loadAllAchievements())
                .thenReturn(Map.of(
                        "WOODCUTTING_MASTER",
                        woodcuttingMaster
                ));

        registry = new AchievementRegistry(loader.loadAllAchievements());
    }

    @Test
    void shouldReturnAchievementByType() {
        Optional<Achievement> result =
                registry.getAchievement(
                        "WOODCUTTING_MASTER"
                );

        assertThat(result)
                .isPresent();

        assertThat(result.orElseThrow().getTitle())
                .isEqualTo("Woodcutting Master");
    }

    @Test
    void shouldReturnEmptyWhenAchievementDoesNotExist() {
        Optional<Achievement> result =
                registry.getAchievement(
                        "QUEST_HUNTER"
                );

        assertThat(result)
                .isEmpty();
    }

    @Test
    void shouldReturnAllLoadedAchievements() {
        Collection<Achievement> result =
                registry.getAllAchievements();

        assertThat(result)
                .hasSize(1);

        assertThat(result)
                .extracting(Achievement::getTitle)
                .containsExactly("Woodcutting Master");
    }

    @Test
    void shouldLoadAchievementsFromLoader() {
        verify(loader).loadAllAchievements();
    }
    @Test
    void registry_ShouldProtectIndexesFromCallerMutationAndSortByStableId() {
        var requirement = new AchievementRequirement(AchievementRequirementType.QUEST_COMPLETED, 5);
        var parent = new Achievement("Same title", "Complete quests", AchievementRank.BRONZE, requirement);
        var child = new Achievement("Same title", "Complete quests", "Quests", AchievementRank.BRONZE, 0, requirement, Set.of("a"));
        var definitions = new HashMap<String, Achievement>();
        definitions.put("b", child);
        definitions.put("a", parent);
        var registry = new AchievementRegistry(definitions);
        definitions.clear();

        assertThat(registry.getIds()).containsExactly("a", "b");
        assertThatThrownBy(() -> registry.dependentsOf("a").clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> registry.getIds().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(registry.dependentsOf("a")).containsExactly("b");
    }
}
