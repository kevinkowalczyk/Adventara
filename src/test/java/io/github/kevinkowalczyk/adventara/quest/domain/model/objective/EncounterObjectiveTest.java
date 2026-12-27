package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EncounterObjectiveTest {

    private static final ObjectiveKey KEY = ObjectiveKey.of("win_the_fight");
    private static final EncounterId ENCOUNTER_ID = EncounterId.of("morwens_end");

    @Nested
    class Construction {

        @Test
        void defaultsAmountToOne() {
            // Act
            EncounterObjective objective = new EncounterObjective(KEY, "Win the Battle", ENCOUNTER_ID);

            // Assert
            assertThat(objective.getKey()).isEqualTo(KEY);
            assertThat(objective.getTitle()).isEqualTo("Win the Battle");
            assertThat(objective.encounterId()).isEqualTo(ENCOUNTER_ID);
            assertThat(objective.getAmount()).isEqualTo(1);
        }

        @ParameterizedTest
        @ValueSource(ints = {-1, 0, 2, 5})
        void rejectsAmountsOtherThanOne(int amount) {
            // Act / Assert
            assertThatThrownBy(() -> new EncounterObjective(KEY, "Win the Battle", ENCOUNTER_ID, amount))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("amount must be 1");
        }

        @Test
        void rejectsNullFields() {
            // Assert
            assertThatThrownBy(() -> new EncounterObjective(null, "Win", ENCOUNTER_ID))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new EncounterObjective(KEY, null, ENCOUNTER_ID))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new EncounterObjective(KEY, "Win", null))
                    .isInstanceOf(NullPointerException.class);
        }
    }
}
