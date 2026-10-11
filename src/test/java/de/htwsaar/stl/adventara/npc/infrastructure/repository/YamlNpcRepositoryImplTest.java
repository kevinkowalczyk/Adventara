package de.htwsaar.stl.adventara.npc.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import java.util.List;
import org.junit.jupiter.api.Test;

class YamlNpcRepositoryImplTest {
    private static NpcDefinition npc(String id, String world, double x, double z) {
        NpcDefinition npc = new NpcDefinition();
        npc.setId(id);
        npc.setWorld(world);
        npc.setX(x);
        npc.setZ(z);
        return npc;
    }

    @Test
    void findByChunk_ShouldUseFlooredBlockCoordinatesAlsoForNegativeValues() {
        NpcDefinition negative = npc("west", "world", -0.5, -16.5);
        NpcDefinition positive = npc("east", "world", 15.9, 16.0);
        var repository = new YamlNpcRepositoryImpl(List.of(negative, positive));

        assertThat(repository.findByChunk("world", -1, -2)).containsExactly(negative);
        assertThat(repository.findByChunk("world", 0, 1)).containsExactly(positive);
    }

    @Test
    void findByChunk_ShouldBeEmptyForUnknownWorldOrChunk() {
        var repository = new YamlNpcRepositoryImpl(List.of(npc("a", "world", 1, 1)));

        assertThat(repository.findByChunk("nether", 0, 0)).isEmpty();
        assertThat(repository.findByChunk("world", 5, 5)).isEmpty();
    }

    @Test
    void find_ShouldReturnEmptyForNullAndUnknownIds() {
        var repository = new YamlNpcRepositoryImpl(List.of(npc("a", "world", 1, 1)));

        assertThat(repository.find(null)).isEmpty();
        assertThat(repository.find("missing")).isEmpty();
        assertThat(repository.find("a")).isPresent();
    }

    @Test
    void constructor_ShouldRejectDuplicateIds() {
        assertThatThrownBy(() -> new YamlNpcRepositoryImpl(
                List.of(npc("a", "world", 1, 1), npc("a", "world", 2, 2))))
                .isInstanceOf(IllegalStateException.class);
    }
}
