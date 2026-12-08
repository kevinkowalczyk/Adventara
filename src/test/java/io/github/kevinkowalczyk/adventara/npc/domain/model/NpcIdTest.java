package io.github.kevinkowalczyk.adventara.npc.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NpcIdTest {

    @Test
    void of_ShouldKeepTheRawValue() {
        assertThat(NpcId.of("farmer").value()).isEqualTo("farmer");
    }

    @Test
    void equalIds_ShouldBeInterchangeableAsMapKeys() {
        assertThat(NpcId.of("a")).isEqualTo(NpcId.of("a")).hasSameHashCodeAs(NpcId.of("a"));
    }

    @Test
    void toString_ShouldBeTheRawValue_SoMessagesStayReadable() {
        assertThat("npc=%s".formatted(NpcId.of("a"))).isEqualTo("npc=a");
    }

    @Test
    void compareTo_ShouldOrderByValue() {
        List<NpcId> sorted = List.of(NpcId.of("b"), NpcId.of("a")).stream().sorted().toList();

        assertThat(sorted).containsExactly(NpcId.of("a"), NpcId.of("b"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t"})
    void of_ShouldReject_ABlankValue(String blank) {
        assertThatThrownBy(() -> NpcId.of(blank)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void of_ShouldReject_Null() {
        assertThatThrownBy(() -> NpcId.of(null)).isInstanceOf(NullPointerException.class);
    }
}
