package io.github.kevinkowalczyk.adventara.quest.bukkit.menu.npc;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.delivery.domain.DeliveryResult;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class NpcDeliveryFeedbackTest {

    @Test
    void of_ShouldReportSuccessWhenAnyObjectiveReceivedItems() {
        NpcDeliveryFeedback.Message message = NpcDeliveryFeedback.of(
                List.of(DeliveryResult.NOT_ENOUGH_ITEMS, DeliveryResult.SUCCESS));

        assertThat(message.success()).isTrue();
        assertThat(message.text()).isEqualTo("Items delivered.");
    }

    @Test
    void of_ShouldExplainTheFirstFailureOtherwise() {
        NpcDeliveryFeedback.Message message = NpcDeliveryFeedback.of(List.of(DeliveryResult.NOT_ENOUGH_ITEMS));

        assertThat(message.success()).isFalse();
        assertThat(message.text()).isEqualTo("You carry nothing to deliver.");
        assertThat(NpcDeliveryFeedback.of(List.of()).text()).isEqualTo(NpcDeliveryFeedback.NOTHING_OPEN);
    }

    @ParameterizedTest
    @EnumSource(DeliveryResult.class)
    void text_ShouldExplainEveryResultInPlainEnglish(DeliveryResult result) {
        assertThat(NpcDeliveryFeedback.text(result)).isNotBlank().doesNotContain(result.name());
    }
}
