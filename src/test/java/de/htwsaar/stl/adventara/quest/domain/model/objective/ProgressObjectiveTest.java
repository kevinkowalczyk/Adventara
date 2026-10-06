package de.htwsaar.stl.adventara.quest.domain.model.objective;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProgressObjectiveTest {
    @Test
    void accessors_ShouldExposeTheConfiguredObjective() {
        // Arrange
        var objective = new ProgressObjective("kill", "Defend Village", QuestTargetType.GOBLIN, 5);

        // Act / Assert
        assertThat(objective.getKey()).isEqualTo("kill");
        assertThat(objective.getTitle()).isEqualTo("Defend Village");
        assertThat(objective.getAmount()).isEqualTo(5);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void construct_ShouldRejectNonPositiveAmounts(int amount) {
        // Act / Assert
        assertThatThrownBy(() -> new ProgressObjective("kill", "Goblins",
                QuestTargetType.GOBLIN, amount)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void construct_ShouldRejectAreasForResourceTargets() {
        // Arrange
        var area = new QuestArea("world", 0, 0, 10);

        // Act / Assert
        assertThatThrownBy(() -> new ProgressObjective("wood", "Wood", QuestTargetType.WOOD,
                5, Optional.of(area))).isInstanceOf(IllegalArgumentException.class);
    }
}
