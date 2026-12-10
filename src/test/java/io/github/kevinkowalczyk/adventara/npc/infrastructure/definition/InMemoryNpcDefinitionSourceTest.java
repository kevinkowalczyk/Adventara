package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.List;
import org.junit.jupiter.api.Test;

class InMemoryNpcDefinitionSourceTest {
    private static NpcDefinition npc(String id, String world, double x, double z) {
        return new NpcDefinition(NpcId.of(id), null, null, world, x, 64, z, 0);
    }

    @Test
    void findByChunk_ShouldUseFlooredBlockCoordinatesAlsoForNegativeValues() {
        NpcDefinition negative = npc("west", "world", -0.5, -16.5);
        NpcDefinition positive = npc("east", "world", 15.9, 16.0);
        var repository = new InMemoryNpcDefinitionSource(List.of(negative, positive));

        assertThat(repository.findByChunk("world", -1, -2)).containsExactly(negative);
        assertThat(repository.findByChunk("world", 0, 1)).containsExactly(positive);
    }

    @Test
    void findByChunk_ShouldBeEmptyForUnknownWorldOrChunk() {
        var repository = new InMemoryNpcDefinitionSource(List.of(npc("a", "world", 1, 1)));

        assertThat(repository.findByChunk("nether", 0, 0)).isEmpty();
        assertThat(repository.findByChunk("world", 5, 5)).isEmpty();
    }

    @Test
    void find_ShouldReturnEmptyForNullAndUnknownIds() {
        var repository = new InMemoryNpcDefinitionSource(List.of(npc("a", "world", 1, 1)));

        assertThat(repository.find(null)).isEmpty();
        assertThat(repository.find(NpcId.of("missing"))).isEmpty();
        assertThat(repository.find(NpcId.of("a"))).isPresent();
    }

    @Test
    void constructor_ShouldRejectDuplicateIds() {
        assertThatThrownBy(() -> new InMemoryNpcDefinitionSource(
                List.of(npc("a", "world", 1, 1), npc("a", "world", 2, 2))))
                .isInstanceOf(IllegalStateException.class);
    }
}
