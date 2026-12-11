package io.github.kevinkowalczyk.adventara.encounters.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterSpawn;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSessionState;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterWaveProgress;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.AdventaraWorldMock;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.Set;
import java.util.concurrent.CompletionException;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BukkitEncounterEntitySpawnerTest extends MockBukkitTestBase {
    private EncounterSession session(UUID playerId) {
        return new EncounterSession(UUID.randomUUID(), playerId, NpcId.of("guide"), EncounterId.of("forest"),
                EncounterSessionState.STARTING, Set.of(), new EncounterWaveProgress(1, 1, 2, 0, 0));
    }

    private BukkitEncounterEntitySpawner spawner() {
        return new BukkitEncounterEntitySpawner(plugin, new EncounterSpawnPositions(),
                new SurfaceEncounterSpawnLocationStrategy(), new TestPlatformTaskScheduler());
    }

    @Nested
    class Spawn {

        @Test
        void returnsACompletedFailureForAnUnknownWorldOrUnspawnableTarget() {
            // Arrange
            var session = session(UUID.randomUUID());
            var spawner = spawner();
            AdventaraWorldMock.addTo(server, "world");

            // Act
            var missingWorld = spawner.spawn(session, new EncounterSpawn("missing", new EncounterCenter(0, 0), 5),
                    EnemyKey.minecraft("zombie")).toCompletableFuture();
            var nonSpawnable = spawner.spawn(session, new EncounterSpawn("world", new EncounterCenter(0, 0), 5),
                    EnemyKey.minecraft("player")).toCompletableFuture();

            // Assert
            assertThat(missingWorld).isCompletedExceptionally();
            assertThat(nonSpawnable).isCompletedExceptionally();
            assertThatThrownBy(missingWorld::join).isInstanceOf(CompletionException.class)
                    .hasMessageContaining("Encounter world is not loaded");
            assertThatThrownBy(nonSpawnable::join).isInstanceOf(CompletionException.class)
                    .hasMessageContaining("No spawnable entity");
        }

        @Disabled("MockBukkit 4.117: EntityMock#setVisibleByDefault is unimplemented")
        @Test
        void createsAndMarksAnEncounterMob() {
            // Arrange
            var world = AdventaraWorldMock.addTo(server, "world");
            PlayerMock owner = server.addPlayer();
            owner.teleport(world.getSpawnLocation());
            EncounterSession session = session(owner.getUniqueId());
            EncounterSpawn spawn = new EncounterSpawn("world", new EncounterCenter(0.0, 0.0), 2);
            BukkitEncounterEntitySpawner spawner = spawner();
            server.getPluginManager().registerEvents(spawner, plugin);

            // A fixed solid pad makes every random point inside the configured radius safe.
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    world.getBlockAt(x, 64, z).setType(Material.STONE);
                }
            }

            // Act
            var spawned = spawner.spawn(session, spawn, EnemyKey.minecraft("zombie")).toCompletableFuture();
            server.getScheduler().performTicks(5);

            // Assert
            assertThat(spawned).isCompleted();
            UUID entityId = spawned.join();
            Entity entity = world.getEntities().stream()
                    .filter(candidate -> candidate.getUniqueId().equals(entityId))
                    .findFirst()
                    .orElseThrow();
            assertThat(entity.getType()).isEqualTo(EntityType.ZOMBIE);
            assertThat(entity.getPersistentDataContainer().get(
                    new NamespacedKey(plugin, "encounter_session"), PersistentDataType.STRING))
                    .isEqualTo(session.id().toString());
            assertThat(entity.getPersistentDataContainer().get(
                    new NamespacedKey(plugin, "encounter_player"), PersistentDataType.STRING))
                    .isEqualTo(owner.getUniqueId().toString());
            assertThat(entity.getPersistentDataContainer().get(
                    new NamespacedKey(plugin, "encounter_id"), PersistentDataType.STRING))
                    .isEqualTo("forest");
            assertThat(entity.isPersistent()).isFalse();
            assertThat(entity.isVisibleByDefault()).isFalse();

            Mob mob = (Mob) entity;
            assertThat(mob.getRemoveWhenFarAway()).isFalse();
            assertThat(mob.getTarget()).isSameAs(owner);
            assertThat(Math.hypot(entity.getLocation().getX(), entity.getLocation().getZ()))
                    .isLessThanOrEqualTo(spawn.radius());
            assertThat(owner.canSee(entity)).isTrue();
        }
    }

    @Nested
    class Remove {

        @Test
        void removingAnUnknownEntityIsIdempotent() {
            // Act
            var removal = spawner().remove(UUID.randomUUID()).toCompletableFuture();

            // Assert
            assertThat(removal).isCompleted();
            assertThat(removal.join()).isNull();
        }
    }
}
