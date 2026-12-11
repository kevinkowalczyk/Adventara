package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DeliveryObjectiveTest {

    @Nested
    class Construct {

        @ParameterizedTest
        @ValueSource(ints = {0, -1})
        void rejectsNonPositiveRequiredAmounts(int amount) {
            // Act & Assert
            assertThatThrownBy(() -> new DeliveryObjective(
                    ObjectiveKey.of("supplies"), "Deliver supplies", NpcId.of("farmer"), "minecraft:bread", amount))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("amount must be positive");
        }
    }

    @Nested
    class Accessors {

        @ParameterizedTest
        @ValueSource(ints = {1, Integer.MAX_VALUE})
        void exposeTheValidatedDeliveryDefinition(int amount) {
            // Arrange
            var delivery = new DeliveryObjective(
                    ObjectiveKey.of("supplies"), "Deliver supplies", NpcId.of("farmer"), "minecraft:bread", amount);

            // Assert
            assertThat(delivery.getKey()).isEqualTo(ObjectiveKey.of("supplies"));
            assertThat(delivery.getTitle()).isEqualTo("Deliver supplies");
            assertThat(delivery.getAmount()).isEqualTo(amount);
            assertThat(delivery.npcId()).isEqualTo(NpcId.of("farmer"));
            assertThat(delivery.item()).isEqualTo("minecraft:bread");
        }
    }
}
