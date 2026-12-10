package io.github.kevinkowalczyk.adventara.dialogue.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DialogueIdTest {

    @Test
    void of_ShouldKeepTheRawValue() {
        assertThat(DialogueId.of("elin_everyday").value()).isEqualTo("elin_everyday");
    }

    @Test
    void equalIds_ShouldBeInterchangeableAsMapKeys() {
        assertThat(DialogueId.of("a")).isEqualTo(DialogueId.of("a")).hasSameHashCodeAs(DialogueId.of("a"));
    }

    @Test
    void toString_ShouldBeTheRawValue_SoMessagesStayReadable() {
        assertThat("dialogue=%s".formatted(DialogueId.of("a"))).isEqualTo("dialogue=a");
    }

    @Test
    void compareTo_ShouldOrderByValue() {
        List<DialogueId> sorted = List.of(DialogueId.of("b"), DialogueId.of("a")).stream().sorted().toList();

        assertThat(sorted).containsExactly(DialogueId.of("a"), DialogueId.of("b"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t"})
    void of_ShouldReject_ABlankValue(String blank) {
        assertThatThrownBy(() -> DialogueId.of(blank)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void of_ShouldReject_Null() {
        assertThatThrownBy(() -> DialogueId.of(null)).isInstanceOf(NullPointerException.class);
    }
}
