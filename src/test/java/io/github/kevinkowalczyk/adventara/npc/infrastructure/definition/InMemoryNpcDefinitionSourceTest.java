package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class InMemoryNpcDefinitionSourceTest {
    private static NpcDefinition npc(String id, String world, double x, double z) {
        return new NpcDefinition(NpcId.of(id), null, null, world, x, 64, z, 0);
    }

    @Nested
    class FindByChunk {

        @Test
        void usesFlooredBlockCoordinatesAlsoForNegativeValues() {
            // Arrange
            NpcDefinition negative = npc("west", "world", -0.5, -16.5);
            NpcDefinition positive = npc("east", "world", 15.9, 16.0);
            var repository = new InMemoryNpcDefinitionSource(List.of(negative, positive));

            // Act
            var negativeChunk = repository.findByChunk("world", -1, -2);
            var positiveChunk = repository.findByChunk("world", 0, 1);

            // Assert
            assertThat(negativeChunk).containsExactly(negative);
            assertThat(positiveChunk).containsExactly(positive);
        }

        @Test
        void isEmptyForUnknownWorldOrChunk() {
            // Arrange
            var repository = new InMemoryNpcDefinitionSource(List.of(npc("a", "world", 1, 1)));

            // Act
            var unknownWorld = repository.findByChunk("nether", 0, 0);
            var unknownChunk = repository.findByChunk("world", 5, 5);

            // Assert
            assertThat(unknownWorld).isEmpty();
            assertThat(unknownChunk).isEmpty();
        }
    }

    @Nested
    class Find {

        @Test
        void returnsEmptyForNullAndUnknownIds() {
            // Arrange
            var repository = new InMemoryNpcDefinitionSource(List.of(npc("a", "world", 1, 1)));

            // Act
            var forNull = repository.find(null);
            var forMissing = repository.find(NpcId.of("missing"));
            var forKnown = repository.find(NpcId.of("a"));

            // Assert
            assertThat(forNull).isEmpty();
            assertThat(forMissing).isEmpty();
            assertThat(forKnown).isPresent();
        }
    }

    @Nested
    class Constructor {

        @Test
        void rejectsDuplicateIds() {
            // Act & Assert
            assertThatThrownBy(() -> new InMemoryNpcDefinitionSource(
                    List.of(npc("a", "world", 1, 1), npc("a", "world", 2, 2))))
                    .isInstanceOf(IllegalStateException.class);
        }
    }
}
