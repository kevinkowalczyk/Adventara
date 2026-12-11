package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ActionObjectiveTest {

    private final BlockTagKey logs = BlockTagKey.minecraft("logs");

    @Nested
    class Accessors {

        @Test
        void exposeTheCommonObjectiveContractForTagsAndStructures() {
            // Arrange
            Objective tag = new BlockTagObjective(ObjectiveKey.of("logs"), "Gather logs", logs, 8);
            Objective structure = new StructureObjective(ObjectiveKey.of("village"), "Find a village", StructureType.VILLAGE, 1);

            // Assert
            assertThat(tag.getKey()).isEqualTo(ObjectiveKey.of("logs"));
            assertThat(tag.getTitle()).isEqualTo("Gather logs");
            assertThat(tag.getAmount()).isEqualTo(8);
            assertThat(structure.getKey()).isEqualTo(ObjectiveKey.of("village"));
            assertThat(structure.getTitle()).isEqualTo("Find a village");
            assertThat(structure.getAmount()).isEqualTo(1);
        }
    }

    @Nested
    class Construct {

        @ParameterizedTest
        @ValueSource(ints = {0, -1})
        void rejectsNonPositiveAmounts(int amount) {
            // Act & Assert
            assertThatThrownBy(() -> new BlockTagObjective(ObjectiveKey.of("key"), "title", logs, amount))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new StructureObjective(ObjectiveKey.of("key"), "title", StructureType.VILLAGE, amount))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void rejectsMissingRequiredFields() {
            // Act & Assert
            assertThatThrownBy(() -> new BlockTagObjective(null, "title", logs, 1))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new BlockTagObjective(ObjectiveKey.of("key"), null, logs, 1))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new BlockTagObjective(ObjectiveKey.of("key"), "title", null, 1))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new StructureObjective(null, "title", StructureType.VILLAGE, 1))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new StructureObjective(ObjectiveKey.of("key"), null, StructureType.VILLAGE, 1))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new StructureObjective(ObjectiveKey.of("key"), "title", null, 1))
                    .isInstanceOf(NullPointerException.class);
        }
    }
}
