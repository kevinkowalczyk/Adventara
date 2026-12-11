package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ObjectiveKeyTest {

    @Nested
    class Of {

        @Test
        void keepsTheRawValue() {
            // Act
            String value = ObjectiveKey.of("fresh_timber").value();

            // Assert
            assertThat(value).isEqualTo("fresh_timber");
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "\t"})
        void rejectsABlankValue(String blank) {
            // Act & Assert
            assertThatThrownBy(() -> ObjectiveKey.of(blank)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void rejectsNull() {
            // Act & Assert
            assertThatThrownBy(() -> ObjectiveKey.of(null)).isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class Equality {

        @Test
        void equalKeysAreInterchangeableAsMapKeys() {
            // Arrange
            ObjectiveKey first = ObjectiveKey.of("a");
            ObjectiveKey second = ObjectiveKey.of("a");

            // Assert
            assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
        }
    }

    @Nested
    class ToStringOf {

        @Test
        void isTheRawValueSoMessagesStayReadable() {
            // Act
            String message = "objective=%s".formatted(ObjectiveKey.of("a"));

            // Assert
            assertThat(message).isEqualTo("objective=a");
        }
    }

    @Nested
    class CompareTo {

        @Test
        void ordersByValue() {
            // Arrange
            List<ObjectiveKey> keys = List.of(ObjectiveKey.of("b"), ObjectiveKey.of("a"));

            // Act
            List<ObjectiveKey> sorted = keys.stream().sorted().toList();

            // Assert
            assertThat(sorted).containsExactly(ObjectiveKey.of("a"), ObjectiveKey.of("b"));
        }
    }
}
