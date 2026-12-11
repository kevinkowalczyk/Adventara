package io.github.kevinkowalczyk.adventara.encounters.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EncounterIdTest {

    @Nested
    class Of {

        @Test
        void keepsTheRawValue() {
            // Act
            String value = EncounterId.of("rescue").value();

            // Assert
            assertThat(value).isEqualTo("rescue");
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "\t"})
        void rejectsABlankValue(String blank) {
            // Act & Assert
            assertThatThrownBy(() -> EncounterId.of(blank)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void rejectsNull() {
            // Act & Assert
            assertThatThrownBy(() -> EncounterId.of(null)).isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class Equality {

        @Test
        void equalIdsAreInterchangeableAsMapKeys() {
            // Act
            EncounterId first = EncounterId.of("a");
            EncounterId second = EncounterId.of("a");

            // Assert
            assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
        }
    }

    @Nested
    class ToString {

        @Test
        void isTheRawValueSoMessagesStayReadable() {
            // Act
            String message = "encounter=%s".formatted(EncounterId.of("a"));

            // Assert
            assertThat(message).isEqualTo("encounter=a");
        }
    }

    @Nested
    class Ordering {

        @Test
        void sortsByValue() {
            // Arrange
            List<EncounterId> ids = List.of(EncounterId.of("b"), EncounterId.of("a"));

            // Act
            List<EncounterId> sorted = ids.stream().sorted().toList();

            // Assert
            assertThat(sorted).containsExactly(EncounterId.of("a"), EncounterId.of("b"));
        }
    }
}
