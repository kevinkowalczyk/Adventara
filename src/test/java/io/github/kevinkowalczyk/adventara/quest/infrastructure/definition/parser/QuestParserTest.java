package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import static org.assertj.core.api.AssertionsForClassTypes.catchThrowable;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionParseException;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.FormerFormatException;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class QuestParserTest {

    private final QuestParser questParser = new YamlQuestParserImpl();

    @Nested
    class Parse {

        @Test
        void parse_ShouldReturnCorrectQuestObject() {
            // Arrange
            String raw =
                    """
                    id: defend_the_village_watch
                    name: Defend the Village Watch
                    description: With the barricades supplied, help the farmer keep hostile creatures away from the village gate.
                    category: FIGHTING
                    start:
                      type: NPC
                      npc: farmer
                    requires:
                      quests: [gather_timber_for_the_watch]
                    objectives:
                      night_patrol:
                        title: Defeat Zombies Near the Gate
                        target: GOBLIN
                        amount: 6
                    rewards:
                      money: 15
                    """;

            // Act
            QuestConfig quest = questParser.parse(stringToStream(raw));

            // Assert
            assertThat(quest)
                    .as("quest object should be equal to its definition")
                    .satisfies(q -> {
                        assertThat(q.getId()).isEqualTo("defend_the_village_watch");
                        assertThat(q.getName()).isEqualTo("Defend the Village Watch");
                        assertThat(q.getCategory()).isEqualTo(QuestType.FIGHTING);
                        assertThat(q.getDescription()).isEqualTo("With the barricades supplied, help the farmer keep hostile creatures away from the village gate.");
                    });
        }

        @Test
        void parse_ShouldThrow_WhenSyntaxIsInvalid() {
            // Arrange
            String raw =
                    """
                    id: defend_the_village_watch
                    name: Defend the Village Watch
                    description: With the barricades supplied, help the farmer keep hostile creatures away from the village gate.
                        category: FIGHTING
                    start:
                      type: NPC
                      npc: farmer
                    requires:
                      quests: [gather_timber_for_the_watch]
                    objectives:
                      night_patrol:
                        title: Defeat Zombies Near the Gate
                        target: GOBLIN
                        amount: 6
                    rewards:
                      money: 15
                    """;

            // Act
            Throwable thrown = catchThrowable(() -> questParser.parse(stringToStream(raw)));

            // Assert
            assertThat(thrown)
                    .as("thrown exception should be a custom type")
                    .isInstanceOf(DefinitionParseException.class);
        }

        @Test
        void parse_ShouldReturnNull_WhenDocumentIsEmpty() {
            // Act
            QuestConfig config = questParser.parse(stringToStream("# nothing here yet"));

            // Assert
            assertThat(config)
                    .as("an empty document defines no quest")
                    .isNull();
        }
    }

    @Nested
    class Keys {

        @Test
        void rejectsTheSameObjectiveKeyTwice() {
            // Arrange
            String raw = """
                    id: twice
                    objectives:
                      stone: {type: BLOCK_BREAK, target: stone}
                      stone: {type: BLOCK_BREAK, target: dirt}
                    """;

            // Act
            Throwable thrown = catchThrowable(() -> questParser.parse(stringToStream(raw)));

            // Assert
            assertThat(thrown).isInstanceOf(DefinitionParseException.class)
                    .hasMessageContaining("duplicate key stone");
        }

        @Test
        void keepsTheOrderOfTheObjectives() {
            // Arrange
            String raw = "objectives:\n  zulu: {}\n  alpha: {}\n  mike: {}\n";

            // Act
            QuestConfig config = questParser.parse(stringToStream(raw));

            // Assert
            org.assertj.core.api.Assertions.assertThat(config.getObjectives().keySet())
                    .containsExactly("zulu", "alpha", "mike");
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "objectives:\n  stone: text", "objectives: text", "rewards: []", "start: NPC",
                "objectives:\n  stone:\n    amount: '2'", "rewards:\n  items:\n    bread: 1.5",
                "rewards:\n  money: '5'", "requires:\n  skills:\n    MINIGN: 1", "start:\n  type: BOARD"
        })
        void rejectsUnexpectedShapesAndValues(String raw) {
            // Act
            Throwable thrown = catchThrowable(() -> questParser.parse(stringToStream(raw)));

            // Assert
            assertThat(thrown).isInstanceOf(DefinitionParseException.class)
                    .hasMessageStartingWith("Could not parse quest");
        }
    }

    @Nested
    class OldFormat {

        @ParameterizedTest
        @ValueSource(strings = {
                "id: old\nmethod: DEFAULT",
                "id: old\nobjectives:\n  - key: stone\nrewards:\n  - name: MONEY\nquestType: FARMING",
                "id: old\nquestType: FARMING\nrequirements: []"
        })
        void namesTheMigrationSection(String raw) {
            // Act
            Throwable thrown = catchThrowable(() -> questParser.parse(stringToStream(raw)));

            // Assert
            assertThat(thrown).isInstanceOf(FormerFormatException.class)
                    .hasMessageStartingWith("uses the old quest format")
                    .hasMessageContaining("docs/quests/definition.md")
                    .hasCauseInstanceOf(DefinitionParseException.class);
        }
    }

    private InputStream stringToStream(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }
}
