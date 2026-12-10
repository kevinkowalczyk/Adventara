package io.github.kevinkowalczyk.adventara.quest.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class QuestIdTest {

    @Test
    void of_ShouldKeepTheRawValue() {
        assertThat(QuestId.of("lumberjack_1").value()).isEqualTo("lumberjack_1");
    }

    @Test
    void equalIds_ShouldBeInterchangeableAsMapKeys() {
        assertThat(QuestId.of("a")).isEqualTo(QuestId.of("a")).hasSameHashCodeAs(QuestId.of("a"));
    }

    @Test
    void toString_ShouldBeTheRawValue_SoMessagesStayReadable() {
        assertThat("quest=%s".formatted(QuestId.of("a"))).isEqualTo("quest=a");
    }

    @Test
    void compareTo_ShouldOrderByValue() {
        List<QuestId> sorted = List.of(QuestId.of("b"), QuestId.of("a")).stream().sorted().toList();

        assertThat(sorted).containsExactly(QuestId.of("a"), QuestId.of("b"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t"})
    void of_ShouldReject_ABlankValue(String blank) {
        assertThatThrownBy(() -> QuestId.of(blank)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void of_ShouldReject_Null() {
        assertThatThrownBy(() -> QuestId.of(null)).isInstanceOf(NullPointerException.class);
    }
}
