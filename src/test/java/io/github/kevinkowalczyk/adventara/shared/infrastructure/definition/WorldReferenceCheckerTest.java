package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.NpcWorldReferenceSource;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaCatalog;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaWorldReferenceSource;
import io.github.kevinkowalczyk.adventara.testsupport.LogEvents;
import io.github.kevinkowalczyk.adventara.testsupport.TestAreas;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WorldReferenceCheckerTest {

    @TempDir
    private Path dataFolder;

    @Nested
    class WarnAboutUnloadedWorlds {

        @Test
        void logsNothingWhenAllReferencedWorldsAreLoaded() throws Throwable {
            // Arrange
            AreaWorldReferenceSource areas = areaSource("""
                    areas:
                      north_road: {world: world, center: {x: 0, z: 0}, radius: 10}
                    """);
            NpcWorldReferenceSource npcs = npcSource(npc("miner", "world_nether"));
            WorldReferenceChecker checker = new WorldReferenceChecker(
                    () -> Set.of("world", "world_nether", "world_the_end"), List.of(areas, npcs));

            // Act
            List<ILoggingEvent> events = LogEvents.during(
                    WorldReferenceChecker.class.getName(), checker::warnAboutUnloadedWorlds);

            // Assert
            assertThat(events).isEmpty();
        }

        @Test
        void warnsWhenOneWorldIsMissing() throws Throwable {
            // Arrange
            AreaWorldReferenceSource areas = areaSource("""
                    areas:
                      north_road: {world: wrold, center: {x: 0, z: 0}, radius: 10}
                    """);
            WorldReferenceChecker checker = new WorldReferenceChecker(
                    () -> Set.of("world", "world_nether", "world_the_end"), List.of(areas));

            // Act
            List<ILoggingEvent> events = LogEvents.during(
                    WorldReferenceChecker.class.getName(), checker::warnAboutUnloadedWorlds);

            // Assert
            assertThat(events).hasSize(1);
            assertThat(events.getFirst().getLevel()).isEqualTo(Level.WARN);
            assertThat(events.getFirst().getFormattedMessage()).isEqualTo("""
                    Worlds that are not loaded (loaded: world, world_nether, world_the_end):
                    areas.yml: 'areas.north_road.world' is not loaded: wrold""");
        }

        @Test
        void warnsOnceInStableOrderForMultipleMissingWorldsAcrossBothFiles() throws Throwable {
            // Arrange
            AreaWorldReferenceSource areas = areaSource("""
                    areas:
                      south_gate: {world: nether_typo, center: {x: 0, z: 0}, radius: 10}
                      north_road: {world: wrold, center: {x: 0, z: 0}, radius: 10}
                    """);
            NpcWorldReferenceSource npcs = npcSource(
                    npc("smith", "missing_a"),
                    npc("miner", "wrold"));
            WorldReferenceChecker checker = new WorldReferenceChecker(
                    () -> Set.of("world_the_end", "world", "world_nether"), List.of(npcs, areas));

            // Act
            List<ILoggingEvent> events = LogEvents.during(
                    WorldReferenceChecker.class.getName(), checker::warnAboutUnloadedWorlds);

            // Assert
            assertThat(events).hasSize(1);
            assertThat(events.getFirst().getLevel()).isEqualTo(Level.WARN);
            assertThat(events.getFirst().getFormattedMessage()).isEqualTo("""
                    Worlds that are not loaded (loaded: world, world_nether, world_the_end):
                    areas.yml: 'areas.north_road.world' is not loaded: wrold
                    areas.yml: 'areas.south_gate.world' is not loaded: nether_typo
                    npcs.yml (miner): 'world' is not loaded: wrold
                    npcs.yml (smith): 'world' is not loaded: missing_a""");
        }

        @Test
        void treatsWorldNamesAsCaseSensitive() throws Throwable {
            // Arrange
            AreaWorldReferenceSource areas = areaSource("""
                    areas:
                      north_road: {world: World, center: {x: 0, z: 0}, radius: 10}
                    """);
            WorldReferenceChecker checker = new WorldReferenceChecker(
                    () -> Set.of("world"), List.of(areas));

            // Act
            List<ILoggingEvent> events = LogEvents.during(
                    WorldReferenceChecker.class.getName(), checker::warnAboutUnloadedWorlds);

            // Assert
            assertThat(events).hasSize(1);
            assertThat(events.getFirst().getLevel()).isEqualTo(Level.WARN);
            assertThat(events.getFirst().getFormattedMessage()).isEqualTo("""
                    Worlds that are not loaded (loaded: world):
                    areas.yml: 'areas.north_road.world' is not loaded: World""");
        }

        @Test
        void logsNothingWhenThereAreNoAreasAndNoNpcs() throws Throwable {
            // Arrange
            AreaWorldReferenceSource areas = new AreaWorldReferenceSource(
                    TestAreas.catalog(dataFolder.resolve("areas.yml")));
            NpcWorldReferenceSource npcs = npcSource();
            WorldReferenceChecker checker = new WorldReferenceChecker(
                    () -> Set.of("world"), List.of(areas, npcs));

            // Act
            List<ILoggingEvent> events = LogEvents.during(
                    WorldReferenceChecker.class.getName(), checker::warnAboutUnloadedWorlds);

            // Assert
            assertThat(events).isEmpty();
        }
    }

    private AreaWorldReferenceSource areaSource(String content) throws IOException {
        Path file = Files.writeString(dataFolder.resolve("areas.yml"), content);
        AreaCatalog catalog = TestAreas.catalog(file);
        return new AreaWorldReferenceSource(catalog);
    }

    private static NpcWorldReferenceSource npcSource(NpcDefinition... definitions) {
        List<NpcDefinition> list = List.of(definitions);
        NpcCatalogQuery query = new NpcCatalogQuery() {
            @Override
            public Optional<NpcDefinition> find(NpcId npcId) {
                return list.stream().filter(npc -> npc.id().equals(npcId)).findFirst();
            }

            @Override
            public List<NpcDefinition> all() {
                return list;
            }

            @Override
            public String displayNameOf(NpcId npcId) {
                return npcId.value();
            }
        };
        return new NpcWorldReferenceSource(query);
    }

    private static NpcDefinition npc(String id, String world) {
        return new NpcDefinition(NpcId.of(id), id, List.of(), world, 0, 64, 0, 0);
    }
}
