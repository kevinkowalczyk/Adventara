package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.InvalidDefinitionException;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.validator.NpcValidator;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.exception.NpcException;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.mapper.NpcDefinitionMapper;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.parser.NpcParserImpl;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NpcLoaderImplTest {

    @TempDir
    Path dataFolder;

    @Nested
    class LoadAllNpcs {

        @Test
        void returnsNoNpcsForAMissingFile() {
            // Act
            List<NpcDefinition> npcs = loader().loadAllNpcs();

            // Assert
            assertThat(npcs).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "# nothing here yet", "npcs:", "npcs: []"})
        void returnsNoNpcsForAFileWithoutDefinitions(String content) throws IOException {
            // Arrange
            write(content);

            // Act
            List<NpcDefinition> npcs = loader().loadAllNpcs();

            // Assert
            assertThat(npcs).isEmpty();
        }

        @Test
        void mapsTheConfiguredNpcs() throws IOException {
            // Arrange
            write("npcs:\n  - id: miner\n    world: world\n");

            // Act
            List<NpcDefinition> npcs = loader().loadAllNpcs();

            // Assert
            assertThat(npcs).extracting(NpcDefinition::id).containsExactly(NpcId.of("miner"));
        }

        @Test
        void failsForBrokenYaml() throws IOException {
            // Arrange
            write("npcs: [unclosed");

            // Act
            Throwable thrown = catchThrowable(() -> loader().loadAllNpcs());

            // Assert
            assertThat(thrown).isInstanceOf(NpcException.class).hasMessageContaining("npcs.yml")
                    .hasCauseInstanceOf(DefinitionParseException.class);
        }

        @Test
        void failsForAnInvalidEntry() throws IOException {
            // Arrange
            write("npcs:\n  - id: miner\n");

            // Act
            Throwable thrown = catchThrowable(() -> loader().loadAllNpcs());

            // Assert
            assertThat(thrown).isInstanceOf(InvalidDefinitionException.class)
                    .hasMessageContaining("npcs.yml: 'npcs[1].world' must not be blank");
        }
    }

    private NpcLoader loader() {
        return new NpcLoaderImpl(dataFolder, new NpcParserImpl(), new NpcValidator(), new NpcDefinitionMapper());
    }

    private void write(String content) throws IOException {
        Files.writeString(dataFolder.resolve("npcs.yml"), content);
    }
}
