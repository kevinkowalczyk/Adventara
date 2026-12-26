package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import static org.assertj.core.api.AssertionsForClassTypes.catchThrowable;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionParseException;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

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
                    questType: FIGHTING
                    deprecated: false
                    objectives:
                      - key: night_patrol
                        title: Defeat Zombies Near the Gate
                        target: GOBLIN
                        amount: 6
                    rewards:
                      - name: MONEY
                        amount: 15
                    requirements:
                      - type: QUEST
                        quest: gather_timber_for_the_watch
                      - type: TALK_TO_NPC
                        npc: farmer
                    """;

            // Act
            QuestConfig quest = questParser.parse(stringToStream(raw));

            // Assert
            assertThat(quest)
                    .as("quest object should be equal to its definition")
                    .satisfies(q -> {
                        assertThat(q.getId()).isEqualTo("defend_the_village_watch");
                        assertThat(q.getName()).isEqualTo("Defend the Village Watch");
                        assertThat(q.getQuestType()).isEqualTo(QuestType.FIGHTING);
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
                        questType: FIGHTING
                    deprecated: false
                    objectives:
                      - key: night_patrol
                        title: Defeat Zombies Near the Gate
                        target: GOBLIN
                        amount: 6
                    rewards:
                      - name: MONEY
                        amount: 15
                    requirements:
                      - type: QUEST
                        quest: gather_timber_for_the_watch
                      - type: TALK_TO_NPC
                        npc: farmer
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

    private InputStream stringToStream(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }
}
