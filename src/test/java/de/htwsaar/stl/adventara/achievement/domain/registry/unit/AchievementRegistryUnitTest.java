package de.htwsaar.stl.adventara.achievement.domain.registry.unit;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRank;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementType;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.loader.AchievementLoader;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AchievementRegistryUnitTest {

    @Mock
    private AchievementLoader loader;

    private AchievementRegistry registry;

    @BeforeEach
    void setUp() {
        Achievement woodcuttingMaster = new Achievement();
        woodcuttingMaster.setTitle("Woodcutting Master");
        woodcuttingMaster.setDescription("Master the art of woodcutting");
        woodcuttingMaster.setRank(AchievementRank.GOLD);

        when(loader.loadAllAchievements())
                .thenReturn(Map.of(
                        AchievementType.WOODCUTTING_MASTER,
                        woodcuttingMaster
                ));

        registry = new AchievementRegistry(loader.loadAllAchievements());
    }

    @Test
    void shouldReturnAchievementByType() {
        Optional<Achievement> result =
                registry.getAchievement(
                        AchievementType.WOODCUTTING_MASTER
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
                        AchievementType.QUEST_HUNTER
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
}