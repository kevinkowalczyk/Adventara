package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.StartConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.StartType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class StartRuleTest {

    private final StartRule rule = new StartRule();
    private final QuestConfig quest = new QuestConfig();

    @Nested
    class Accepts {

        @Test
        void aQuestWithoutTheBlock() {
            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @ParameterizedTest
        @NullSource
        @EnumSource(value = StartType.class, names = {"JOURNAL", "DIALOGUE"})
        void aTypeWithoutNpc(StartType type) {
            // Arrange
            start(type, null);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void aKnownNpc() {
            // Arrange
            start(StartType.NPC, "miner");

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }
    }

    @Nested
    class Rejects {

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void anNpcStartWithoutNpc(String npc) {
            // Arrange
            start(StartType.NPC, npc);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'start.npc' must not be blank");
        }

        @Test
        void anUnknownNpc() {
            // Arrange
            start(StartType.NPC, "ghost");

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'start.npc' does not exist: ghost");
        }

        @ParameterizedTest
        @CsvSource({"JOURNAL, JOURNAL", "DIALOGUE, DIALOGUE", ", JOURNAL"})
        void anNpcForOtherTypes(StartType type, String named) {
            // Arrange
            start(type, "miner");

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'start.npc' must not be set for " + named);
        }
    }

    private void start(StartType type, String npc) {
        StartConfig start = new StartConfig();
        start.setType(type);
        start.setNpc(npc);
        quest.setStart(start);
    }

    private List<String> validate() {
        ConfigProblems problems = new ConfigProblems();
        rule.validate(new QuestValidationContext(
                quest, List.of(quest), Set.of(), Set.of("miner"), Set.of(), Set.of()), problems);
        return problems.lines();
    }
}
