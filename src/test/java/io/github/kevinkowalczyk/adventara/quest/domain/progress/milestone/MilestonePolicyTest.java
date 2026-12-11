package io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MilestonePolicyTest {

    @ParameterizedTest(name = "{0}/{1} -> {2}")
    @CsvSource(nullValues = "NONE_REACHED", value = {
            // long objectives show every milestone
            "0, 20, NONE_REACHED",
            "4, 20, NONE_REACHED",
            "5, 20, QUARTER",
            "10, 20, HALF",
            "15, 20, THREE_QUARTERS",
            "20, 20, DONE",
            "25, 20, DONE",
            // medium objectives only show half and done
            "2, 8, NONE_REACHED",
            "4, 8, HALF",
            "7, 8, HALF",
            "8, 8, DONE",
            // short objectives only show done
            "3, 4, NONE_REACHED",
            "4, 4, DONE",
            "1, 1, DONE"
    })
    void reachedDependsOnPercentageAndObjectiveLength(
            int current, int required, QuestProgressMileStone expected) {
        // Act
        Optional<QuestProgressMileStone> reached = MilestonePolicy.reached(current, required);

        // Assert
        assertThat(reached).isEqualTo(Optional.ofNullable(expected));
    }
}
