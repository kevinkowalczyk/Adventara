package io.github.kevinkowalczyk.adventara.npc.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NpcIdTest {

    @Nested
    class Of {

        @Test
        void keepsTheRawValue() {
            // Act
            String value = NpcId.of("farmer").value();

            // Assert
            assertThat(value).isEqualTo("farmer");
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "\t"})
        void rejectsABlankValue(String blank) {
            // Act & Assert
            assertThatThrownBy(() -> NpcId.of(blank)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void rejectsNull() {
            // Act & Assert
            assertThatThrownBy(() -> NpcId.of(null)).isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class Equality {

        @Test
        void equalIdsAreInterchangeableAsMapKeys() {
            // Act
            NpcId first = NpcId.of("a");
            NpcId second = NpcId.of("a");

            // Assert
            assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
        }
    }

    @Nested
    class ToString {

        @Test
        void isTheRawValueSoMessagesStayReadable() {
            // Act
            String message = "npc=%s".formatted(NpcId.of("a"));

            // Assert
            assertThat(message).isEqualTo("npc=a");
        }
    }

    @Nested
    class Ordering {

        @Test
        void sortsByValue() {
            // Arrange
            List<NpcId> ids = List.of(NpcId.of("b"), NpcId.of("a"));

            // Act
            List<NpcId> sorted = ids.stream().sorted().toList();

            // Assert
            assertThat(sorted).containsExactly(NpcId.of("a"), NpcId.of("b"));
        }
    }
}
