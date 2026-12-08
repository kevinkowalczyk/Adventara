package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ObjectiveKeyTest {

    @Test
    void of_ShouldKeepTheRawValue() {
        assertThat(ObjectiveKey.of("fresh_timber").value()).isEqualTo("fresh_timber");
    }

    @Test
    void equalKeys_ShouldBeInterchangeableAsMapKeys() {
        assertThat(ObjectiveKey.of("a")).isEqualTo(ObjectiveKey.of("a")).hasSameHashCodeAs(ObjectiveKey.of("a"));
    }

    @Test
    void toString_ShouldBeTheRawValue_SoMessagesStayReadable() {
        assertThat("objective=%s".formatted(ObjectiveKey.of("a"))).isEqualTo("objective=a");
    }

    @Test
    void compareTo_ShouldOrderByValue() {
        List<ObjectiveKey> sorted = List.of(ObjectiveKey.of("b"), ObjectiveKey.of("a")).stream().sorted().toList();

        assertThat(sorted).containsExactly(ObjectiveKey.of("a"), ObjectiveKey.of("b"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t"})
    void of_ShouldReject_ABlankValue(String blank) {
        assertThatThrownBy(() -> ObjectiveKey.of(blank)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void of_ShouldReject_Null() {
        assertThatThrownBy(() -> ObjectiveKey.of(null)).isInstanceOf(NullPointerException.class);
    }
}
