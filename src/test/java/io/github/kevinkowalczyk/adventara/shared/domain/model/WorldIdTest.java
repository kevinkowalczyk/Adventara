package io.github.kevinkowalczyk.adventara.shared.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorldIdTest {

    private static final UUID FIRST = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Nested
    class Of {

        @Test
        void keepsTheRawValue() {
            // Act
            var id = WorldId.of(FIRST);

            // Assert
            assertThat(id.value()).isEqualTo(FIRST);
        }

        @Test
        void rejectsNull() {
            // Act & Assert
            assertThatThrownBy(() -> WorldId.of(null)).isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class Equality {

        @Test
        void equalIdsAreInterchangeableAsMapKeys() {
            // Act
            var first = WorldId.of(FIRST);
            var second = WorldId.of(FIRST);

            // Assert
            assertThat(first).isEqualTo(second).hasSameHashCodeAs(WorldId.of(FIRST));
        }
    }

    @Nested
    class ToStringText {

        @Test
        void isTheUuidTextSoMessagesStayReadable() {
            // Act
            String message = "world=%s".formatted(WorldId.of(FIRST));

            // Assert
            assertThat(message).isEqualTo("world=" + FIRST);
        }
    }

    @Nested
    class CompareTo {

        @Test
        void ordersByValue() {
            // Act
            List<WorldId> sorted = List.of(WorldId.of(SECOND), WorldId.of(FIRST)).stream().sorted().toList();

            // Assert
            assertThat(sorted).containsExactly(WorldId.of(FIRST), WorldId.of(SECOND));
        }
    }
}
