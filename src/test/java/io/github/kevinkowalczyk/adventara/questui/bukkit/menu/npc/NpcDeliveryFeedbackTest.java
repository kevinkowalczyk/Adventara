package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.npc;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.delivery.domain.DeliveryResult;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class NpcDeliveryFeedbackTest {

    @Nested
    class Of {

        @Test
        void reportsSuccessWhenAnyObjectiveReceivedItems() {
            // Act
            NpcDeliveryFeedback.Message message = NpcDeliveryFeedback.of(
                    List.of(DeliveryResult.NOT_ENOUGH_ITEMS, DeliveryResult.SUCCESS));

            // Assert
            assertThat(message.success()).isTrue();
            assertThat(message.text()).isEqualTo("Items delivered.");
        }

        @Test
        void explainsTheFirstFailureOtherwise() {
            // Act
            NpcDeliveryFeedback.Message message = NpcDeliveryFeedback.of(List.of(DeliveryResult.NOT_ENOUGH_ITEMS));
            String nothingOpen = NpcDeliveryFeedback.of(List.of()).text();

            // Assert
            assertThat(message.success()).isFalse();
            assertThat(message.text()).isEqualTo("You carry nothing to deliver.");
            assertThat(nothingOpen).isEqualTo(NpcDeliveryFeedback.NOTHING_OPEN);
        }
    }

    @Nested
    class Text {

        @ParameterizedTest
        @EnumSource(DeliveryResult.class)
        void explainsEveryResultInPlainEnglish(DeliveryResult result) {
            // Act
            String text = NpcDeliveryFeedback.text(result);

            // Assert
            assertThat(text).isNotBlank().doesNotContain(result.name());
        }
    }
}
