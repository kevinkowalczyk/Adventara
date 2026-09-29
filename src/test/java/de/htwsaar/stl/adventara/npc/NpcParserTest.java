package de.htwsaar.stl.adventara.npc;

import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.infrastructure.parser.NpcParser;
import de.htwsaar.stl.adventara.npc.infrastructure.parser.NpcParserImpl;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NpcParserTest {

    private NpcParser parser = new NpcParserImpl();

    @Test
    void parse_ShouldParseDefinition_AndReturnCorrectDefinition() {
        String npc = """
                npcs:
                  - id: miner
                    displayName: "Miner"
                    world: world
                    x: 120.5
                    y: 64.0
                    z: -340.5
                    yaw: 90.0
                """;

        List<NpcDefinition> definitions = parser.parse(stringToStream(npc));

        NpcDefinition definition = new NpcDefinition();
        definition.setId("miner");
        definition.setDisplayName("Miner");
        definition.setWorld("world");
        definition.setX(120.5d);
        definition.setY(64.0);
        definition.setZ(-340.5d);
        definition.setYaw(90.0d);

        assertThat(definitions).hasSize(1);

        assertThat(definitions.getFirst())
                .usingRecursiveComparison()
                .isEqualTo(definition);
    }


    private InputStream stringToStream(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }
}