package io.github.kevinkowalczyk.adventara.encounters.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EncounterIdTest {

    @Test
    void of_ShouldKeepTheRawValue() {
        assertThat(EncounterId.of("rescue").value()).isEqualTo("rescue");
    }

    @Test
    void equalIds_ShouldBeInterchangeableAsMapKeys() {
        assertThat(EncounterId.of("a")).isEqualTo(EncounterId.of("a")).hasSameHashCodeAs(EncounterId.of("a"));
    }

    @Test
    void toString_ShouldBeTheRawValue_SoMessagesStayReadable() {
        assertThat("encounter=%s".formatted(EncounterId.of("a"))).isEqualTo("encounter=a");
    }

    @Test
    void compareTo_ShouldOrderByValue() {
        List<EncounterId> sorted = List.of(EncounterId.of("b"), EncounterId.of("a")).stream().sorted().toList();

        assertThat(sorted).containsExactly(EncounterId.of("a"), EncounterId.of("b"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t"})
    void of_ShouldReject_ABlankValue(String blank) {
        assertThatThrownBy(() -> EncounterId.of(blank)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void of_ShouldReject_Null() {
        assertThatThrownBy(() -> EncounterId.of(null)).isInstanceOf(NullPointerException.class);
    }
}
