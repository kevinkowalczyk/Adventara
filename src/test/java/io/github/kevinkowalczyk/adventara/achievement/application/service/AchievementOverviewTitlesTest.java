package io.github.kevinkowalczyk.adventara.achievement.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementPrerequisite;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.QuestRequirements;
import io.github.kevinkowalczyk.adventara.testsupport.FakeAchievementSources;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryAchievementDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryAchievementStateStore;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AchievementOverviewTitlesTest {
    @Test
    void resolvesPrerequisiteTitlesWithoutChangingPlayerState() {
        // Arrange
        var definitions = new InMemoryAchievementDefinitions();
        definitions.put("intro", definition("First Chapter", Set.of()));
        definitions.put("expert", definition("Story Expert", Set.of("intro")));
        var store = new InMemoryAchievementStateStore();
        var sources = new FakeAchievementSources();
        UUID player = UUID.randomUUID();
        store.withPlayer(player, state -> { state.setReady(true); return null; });
        var query = new AchievementOverviewService(store, definitions,
                new AchievementSourceProgress(sources.providers()));

        // Act
        var entry = query.overview(player).entries().getLast();

        // Assert
        assertThat(entry.prerequisites()).containsExactly(new AchievementPrerequisite("First Chapter", false));
        assertThat(entry.prerequisitesMet()).isFalse();
        assertThatThrownBy(() -> entry.prerequisites().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(store.dirtyMarks(player)).isZero();

        // Arrange
        store.withPlayer(player, state -> { state.unlocks().put("intro", Instant.EPOCH); return null; });

        // Act
        var unlocked = query.overview(player).entries().getLast();

        // Assert
        assertThat(unlocked.prerequisitesMet()).isTrue();
        assertThat(unlocked.prerequisites()).containsExactly(new AchievementPrerequisite("First Chapter", true));
        assertThat(store.dirtyMarks(player)).isZero();
    }

    private static Achievement definition(String title, Set<String> prerequisites) {
        return new Achievement(title, "Complete quests", "Quests", AchievementRank.GOLD, 0,
                new QuestRequirements.Completed(5), prerequisites);
    }
}
