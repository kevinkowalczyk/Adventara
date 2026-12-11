package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.config.NpcFileConfig;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.exception.NpcException;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.mapper.NpcDefinitionMapper;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.parser.NpcParser;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.parser.NpcParserImpl;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class NpcParserTest {
    private final NpcParser parser = new NpcParserImpl();
    private final NpcDefinitionMapper mapper = new NpcDefinitionMapper();

    private List<NpcDefinition> load(String yaml) {
        NpcFileConfig config = parser.parse(stream(yaml));
        return mapper.map("npcs.yml", config);
    }

    @Nested
    class Mapping {

        @Test
        void buildsAnImmutableDefinitionFromTheYaml() {
            // Act
            List<NpcDefinition> definitions = load("""
                    npcs:
                      - id: miner
                        displayName: "Miner"
                        dialogues: [miner_intro]
                        world: world
                        x: 120.5
                        y: 64.0
                        z: -340.5
                        yaw: 90.0
                    """);

            // Assert
            assertThat(definitions).containsExactly(new NpcDefinition(
                    NpcId.of("miner"), "Miner", List.of("miner_intro"), "world", 120.5, 64.0, -340.5, 90.0));
        }

        @Test
        void mapsTheYamlIdToAnNpcId() {
            // Act
            List<NpcDefinition> definitions = load("""
                    npcs:
                      - id: farmer
                        world: world
                    """);

            // Assert
            assertThat(definitions.getFirst().id()).isEqualTo(NpcId.of("farmer"));
        }

        @Test
        void treatsMissingDialoguesAsEmpty() {
            // Act
            var definitions = load("""
                    npcs:
                      - id: farmer
                        world: world
                    """);

            // Assert
            assertThat(definitions.getFirst().dialogueIds()).isEmpty();
        }
    }

    @Nested
    class RejectInvalidFiles {

        @Test
        void reportsBlankIdsAsConfigurationErrorsNotIllegalArguments() {
            // Act & Assert
            assertThatThrownBy(() -> load("npcs:\n  - id: \" \"\n    world: world\n"))
                    .isInstanceOf(NpcException.class).hasMessageContaining("without an id")
                    .isNotInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void rejectsAMissingNpcsList() {
            // Act & Assert
            assertThatThrownBy(() -> load("npcs:\n"))
                    .isInstanceOf(NpcException.class).hasMessageContaining("npcs.yml");
        }

        @Test
        void rejectsEntriesWithoutIdOrWorld() {
            // Act & Assert
            assertThatThrownBy(() -> load("npcs:\n  - world: world\n"))
                    .isInstanceOf(NpcException.class).hasMessageContaining("without an id");
            assertThatThrownBy(() -> load("npcs:\n  - id: a\n"))
                    .isInstanceOf(NpcException.class).hasMessageContaining("no world");
        }

        @Test
        void rejectsDuplicateIds() {
            // Act & Assert
            assertThatThrownBy(() -> load("""
                    npcs:
                      - id: a
                        world: world
                      - id: a
                        world: world
                    """)).isInstanceOf(NpcException.class).hasMessageContaining("duplicate NPC id a");
        }
    }

    private static InputStream stream(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }
}
