package io.github.kevinkowalczyk.adventara.shared.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WorldIdTest {

    private static final UUID FIRST = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Test
    void of_ShouldKeepTheRawValue() {
        assertThat(WorldId.of(FIRST).value()).isEqualTo(FIRST);
    }

    @Test
    void equalIds_ShouldBeInterchangeableAsMapKeys() {
        assertThat(WorldId.of(FIRST)).isEqualTo(WorldId.of(FIRST)).hasSameHashCodeAs(WorldId.of(FIRST));
    }

    @Test
    void toString_ShouldBeTheUuidText_SoMessagesStayReadable() {
        assertThat("world=%s".formatted(WorldId.of(FIRST))).isEqualTo("world=" + FIRST);
    }

    @Test
    void compareTo_ShouldOrderByValue() {
        List<WorldId> sorted = List.of(WorldId.of(SECOND), WorldId.of(FIRST)).stream().sorted().toList();

        assertThat(sorted).containsExactly(WorldId.of(FIRST), WorldId.of(SECOND));
    }

    @Test
    void of_ShouldReject_Null() {
        assertThatThrownBy(() -> WorldId.of(null)).isInstanceOf(NullPointerException.class);
    }
}
