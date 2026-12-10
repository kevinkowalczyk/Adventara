package io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.persistence;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.shared.domain.ChunkKeys;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.WorldRepository;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTestConfig;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

import java.nio.ByteBuffer;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@ContextConfiguration(classes = DatabaseIntegrationTestConfig.class)
class PlacedBlockRepositoryJooqImplTest extends DatabaseIntegrationTest {

    private static final WorldId WORLD = WorldId.of(UUID.fromString("3b1f5d6e-2a56-4c1c-8d14-6f0f9f3f0a01"));
    private static final WorldId OTHER_WORLD = WorldId.of(UUID.fromString("9c2e7a10-41d8-4b6f-a5d2-1e7b8c0d4f02"));
    private static final long CHUNK = ChunkKeys.of(-3, 7);

    @Autowired
    private WorldRepository worldRepository;

    // Not a shared bean: it remembers world ids, which the cleanup between tests invalidates.
    private PlacedBlockRepository repository;

    @BeforeEach
    void createRepository() {
        repository = new PlacedBlockRepositoryJooqImpl(dsl, worldRepository);
    }

    @Test
    void save_ShouldCreateTheWorldRowOnFirstUseAndRoundTripTheBlocks() {
        // Arrange
        assertThat(worldRows(WORLD)).isZero();

        // Act
        repository.save(WORLD, CHUNK, new IntOpenHashSet(new int[]{5, 255, 98303}));

        // Assert
        assertThat(worldRows(WORLD)).as("worlds loaded after startup need no registration").isEqualTo(1);
        assertThat(repository.find(WORLD, CHUNK)).hasValueSatisfying(
                blocks -> assertThat(blocks).containsExactlyInAnyOrder(5, 255, 98303));
    }

    @Test
    void find_ShouldReturnEmptyForAnUnknownWorldWithoutCreatingIt() {
        // Act
        var found = repository.find(OTHER_WORLD, CHUNK);

        // Assert
        assertThat(found).isEmpty();
        assertThat(worldRows(OTHER_WORLD)).isZero();
    }

    @Test
    void save_ShouldReplaceTheStoredSetAndKeepWorldsSeparate() {
        // Arrange
        repository.save(WORLD, CHUNK, new IntOpenHashSet(new int[]{1, 2}));
        repository.save(OTHER_WORLD, CHUNK, new IntOpenHashSet(new int[]{9}));

        // Act
        repository.save(WORLD, CHUNK, new IntOpenHashSet(new int[]{3}));

        // Assert
        assertThat(repository.find(WORLD, CHUNK)).hasValueSatisfying(
                blocks -> assertThat(blocks).containsExactly(3));
        assertThat(repository.find(OTHER_WORLD, CHUNK)).hasValueSatisfying(
                blocks -> assertThat(blocks).containsExactly(9));
    }

    @Test
    void delete_ShouldRemoveOnlyTheRequestedChunkAndTolerateUnknownWorlds() {
        // Arrange
        long otherChunk = ChunkKeys.of(1, 1);
        repository.save(WORLD, CHUNK, new IntOpenHashSet(new int[]{1}));
        repository.save(WORLD, otherChunk, new IntOpenHashSet(new int[]{2}));

        // Act
        repository.delete(WORLD, CHUNK);
        repository.delete(OTHER_WORLD, CHUNK);

        // Assert
        assertThat(repository.find(WORLD, CHUNK)).isEmpty();
        assertThat(repository.find(WORLD, otherChunk)).isPresent();
        assertThat(worldRows(OTHER_WORLD)).isZero();
    }

    @Test
    void find_ShouldReadRowsStoredWithTheLegacyFormat() {
        // Arrange: world id and chunk key as written by earlier versions
        int worldId = worldRepository.getOrCreate(WORLD.value());
        byte[] data = ByteBuffer.allocate(Integer.BYTES * 3)
                .putInt(2).putInt(17).putInt(16384).array();
        dsl.execute("INSERT INTO placed_blocks (world_id, chunk_key, blocks) VALUES (?, ?, ?)",
                worldId, CHUNK, data);

        // Act
        var found = repository.find(WORLD, CHUNK);

        // Assert
        assertThat(found).hasValueSatisfying(blocks -> assertThat(blocks).containsExactlyInAnyOrder(17, 16384));
    }

    private int worldRows(WorldId world) {
        return dsl.fetchCount(table("worlds"), field("uuid").eq(world.toString()));
    }
}
