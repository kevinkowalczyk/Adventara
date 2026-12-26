package io.github.kevinkowalczyk.adventara.npc.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.npc.application.service.NpcCatalogQueryService;
import io.github.kevinkowalczyk.adventara.npc.application.service.NpcPresentationService;
import io.github.kevinkowalczyk.adventara.npc.bukkit.NpcKeys;
import io.github.kevinkowalczyk.adventara.npc.bukkit.adapter.BukkitNpcPresentationAdapter;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryNpcCatalog;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryNpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingNpcPresentationUseCase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.entity.Villager;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;

class NpcSpawnerMockBukkitTest extends MockBukkitTestBase {
    @Test
    void chunkEventsAndShutdownPassOnlyWorldNameAndChunkCoordinates() {
        // Arrange
        var world = server.addSimpleWorld("village");
        var chunk = world.getChunkAt(-2, 6);
        var useCase = new RecordingNpcPresentationUseCase();
        var npcs = new InMemoryNpcCatalogQuery(new NpcDefinition(
                NpcId.of("farmer"), "Farmer Elin", List.of(), "village", -30, 64, 100, 0));
        var listener = new NpcSpawner(useCase, npcs);
        server.getPluginManager().registerEvents(listener, plugin);

        // Act
        server.getPluginManager().callEvent(new ChunkLoadEvent(chunk, false));
        server.getPluginManager().callEvent(new ChunkUnloadEvent(chunk));
        listener.destroy();

        // Assert
        assertThat(useCase.initialized()).containsExactly(
                new RecordingNpcPresentationUseCase.Chunk("village", -2, 6));
        assertThat(useCase.removed()).containsExactly(
                new RecordingNpcPresentationUseCase.Chunk("village", -2, 6));
        assertThat(useCase.shutdownCalls()).isEqualTo(1);
    }

    @Test
    void ignoresChunksOnAServerWithoutNpcs() {
        // Arrange
        var world = server.addSimpleWorld("village");
        var chunk = world.getChunkAt(0, 0);
        chunk.load();
        var useCase = new RecordingNpcPresentationUseCase();
        var listener = new NpcSpawner(useCase, new InMemoryNpcCatalogQuery());
        server.getPluginManager().registerEvents(listener, plugin);

        // Act
        listener.initialize();
        server.getPluginManager().callEvent(new ChunkLoadEvent(chunk, false));
        server.getPluginManager().callEvent(new ChunkUnloadEvent(chunk));

        // Assert
        assertThat(useCase.initialized()).isEmpty();
        assertThat(useCase.removed()).isEmpty();
    }

    @Test
    void destroyRemovesNpcCreatedThroughTheRealPresentationAdapter() {
        // Arrange
        var world = server.addSimpleWorld("world");
        var chunk = world.getChunkAt(0, 0);
        // MockBukkit treats the primary test thread as owner of every region.
        assertThat(Bukkit.isOwnedByCurrentRegion(world, 0, 0)).isTrue();
        var catalog = new InMemoryNpcCatalog(new NpcDefinition(
                NpcId.of("farmer"), "Farmer Elin", List.of(), "world", 1.5, 64, 1.5, 0));
        var adapter = new BukkitNpcPresentationAdapter(plugin);
        var presentationService = new NpcPresentationService(catalog, adapter);
        var spawner = new NpcSpawner(presentationService, new NpcCatalogQueryService(catalog));
        server.getPluginManager().registerEvents(spawner, plugin);

        // Act
        // The load event reaches initializeChunk -> service -> real Bukkit presentation adapter.
        server.getPluginManager().callEvent(new ChunkLoadEvent(chunk, false));
        server.getScheduler().performTicks(1);

        // Assert
        var villager = world.getEntitiesByClass(Villager.class).iterator().next();
        assertThat(world.getEntitiesByClass(Villager.class)).hasSize(1);
        assertThat(villager.getPersistentDataContainer().get(
                NpcKeys.npcId(plugin), PersistentDataType.STRING)).isEqualTo("farmer");
        assertThat(villager.isValid()).isTrue();

        // Act
        // Exercise the actual lifecycle chain: NpcSpawner.destroy -> service.shutdown -> adapter.remove.
        spawner.destroy();
        server.getScheduler().performTicks(1);

        // Assert
        assertThat(villager.isValid()).isFalse();
        assertThat(world.getEntitiesByClass(Villager.class)).isEmpty();
    }
}
