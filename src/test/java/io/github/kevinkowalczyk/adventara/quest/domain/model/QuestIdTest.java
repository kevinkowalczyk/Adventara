package io.github.kevinkowalczyk.adventara.quest.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class QuestIdTest {

    @Nested
    class Of {

        @Test
        void keepsTheRawValue() {
            // Act
            String value = QuestId.of("lumberjack_1").value();

            // Assert
            assertThat(value).isEqualTo("lumberjack_1");
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "\t"})
        void rejectsABlankValue(String blank) {
            // Act & Assert
            assertThatThrownBy(() -> QuestId.of(blank)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void rejectsNull() {
            // Act & Assert
            assertThatThrownBy(() -> QuestId.of(null)).isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class Equality {

        @Test
        void equalIdsAreInterchangeableAsMapKeys() {
            // Act
            QuestId first = QuestId.of("a");
            QuestId second = QuestId.of("a");

            // Assert
            assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
        }
    }

    @Nested
    class ToStringOf {

        @Test
        void isTheRawValueSoMessagesStayReadable() {
            // Act
            String message = "quest=%s".formatted(QuestId.of("a"));

            // Assert
            assertThat(message).isEqualTo("quest=a");
        }
    }

    @Nested
    class CompareTo {

        @Test
        void ordersByValue() {
            // Arrange
            List<QuestId> ids = List.of(QuestId.of("b"), QuestId.of("a"));

            // Act
            List<QuestId> sorted = ids.stream().sorted().toList();

            // Assert
            assertThat(sorted).containsExactly(QuestId.of("a"), QuestId.of("b"));
        }
    }
}
