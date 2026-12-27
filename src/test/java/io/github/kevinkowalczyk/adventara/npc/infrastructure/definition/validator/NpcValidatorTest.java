package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.validator;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.parser.NpcParserImpl;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class NpcValidatorTest {

    @Test
    void acceptsNpcsWithAndWithoutDialogues() {
        // Act
        List<String> problems = validate("""
                npcs:
                  - {id: miner, world: world, dialogues: [miner_intro]}
                  - {id: farmer, world: world}
                """);

        // Assert
        assertThat(problems).isEmpty();
    }

    @Test
    void reportsEveryProblemAtOnce() {
        // Act
        List<String> problems = validate("""
                npcs:
                  - {id: ' ', world: world}
                  - {id: miner}
                  - {id: miner, world: world, dialogues: [intro, ' ', null]}
                  -
                """);

        // Assert
        assertThat(problems).containsExactly(
                "'npcs[1].id' must not be blank",
                "'npcs[2].world' must not be blank",
                "'npcs[3].id' is used by more than one NPC: miner",
                "'npcs[3].dialogues[2]' must not be blank",
                "'npcs[3].dialogues[3]' must not be empty",
                "'npcs[4]' must not be empty");
    }

    @Test
    void needsAtLeastOneNpc() {
        // Act & Assert
        assertThat(validate("npcs:")).containsExactly("'npcs' must not be empty");
    }

    private static List<String> validate(String yaml) {
        ConfigProblems problems = new ConfigProblems();
        new NpcValidator().validate(new NpcParserImpl().parse(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8))), problems);
        return problems.lines();
    }
}
