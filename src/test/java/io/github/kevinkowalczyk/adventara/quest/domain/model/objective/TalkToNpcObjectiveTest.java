package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TalkToNpcObjectiveTest {

    @Nested
    class Construction {

        @Test
        void defaultsAmountToOne() {
            // Act
            TalkToNpcObjective objective = new TalkToNpcObjective(
                    ObjectiveKey.of("warn_bram"), "Warn Bram", NpcId.of("miner"));

            // Assert
            assertThat(objective.getAmount()).isEqualTo(1);
            assertThat(objective.npcId()).isEqualTo(NpcId.of("miner"));
        }

        @ParameterizedTest
        @ValueSource(ints = {-1, 0, 2, 5})
        void rejectsAmountsOtherThanOne(int amount) {
            // Act / Assert
            assertThatThrownBy(() -> new TalkToNpcObjective(
                    ObjectiveKey.of("warn_bram"), "Warn Bram", NpcId.of("miner"), amount))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("1");
        }
    }
}
