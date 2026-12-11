package io.github.kevinkowalczyk.adventara.dialogue.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DialogueIdTest {

    @Nested
    class Of {

        @Test
        void keepsTheRawValue() {
            // Act
            String value = DialogueId.of("elin_everyday").value();

            // Assert
            assertThat(value).isEqualTo("elin_everyday");
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "\t"})
        void rejectsABlankValue(String blank) {
            // Act & Assert
            assertThatThrownBy(() -> DialogueId.of(blank)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void rejectsNull() {
            // Act & Assert
            assertThatThrownBy(() -> DialogueId.of(null)).isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class Equality {

        @Test
        void equalIdsAreInterchangeableAsMapKeys() {
            // Act
            DialogueId first = DialogueId.of("a");
            DialogueId second = DialogueId.of("a");
            DialogueId third = DialogueId.of("a");

            // Assert
            assertThat(first).isEqualTo(second).hasSameHashCodeAs(third);
        }
    }

    @Nested
    class ToString {

        @Test
        void isTheRawValueSoMessagesStayReadable() {
            // Act
            String message = "dialogue=%s".formatted(DialogueId.of("a"));

            // Assert
            assertThat(message).isEqualTo("dialogue=a");
        }
    }

    @Nested
    class CompareTo {

        @Test
        void ordersByValue() {
            // Act
            List<DialogueId> sorted = List.of(DialogueId.of("b"), DialogueId.of("a")).stream().sorted().toList();

            // Assert
            assertThat(sorted).containsExactly(DialogueId.of("a"), DialogueId.of("b"));
        }
    }
}
