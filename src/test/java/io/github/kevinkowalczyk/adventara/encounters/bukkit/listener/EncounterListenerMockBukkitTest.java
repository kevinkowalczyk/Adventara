package io.github.kevinkowalczyk.adventara.encounters.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSessionState;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterWaveProgress;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryEncounterSessionQuery;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingEncounterSessionControl;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.Set;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.ZombieMock;

class EncounterListenerMockBukkitTest extends MockBukkitTestBase {
    private EncounterSession session(UUID sessionId, UUID playerId, UUID enemyId,
                                     EncounterSessionState state, EncounterId encounter) {
        return new EncounterSession(sessionId, playerId, NpcId.of("npc"), encounter, state, Set.of(enemyId),
                new EncounterWaveProgress(2, 3, 4, 0, 0));
    }

    @Nested
    class TargetListener {

        @Test
        void keepsEncounterMobFocusedOnItsOwnerAndClearsStoppedSessions() {
            // Arrange
            var world = server.addSimpleWorld("world");
            var owner = server.addPlayer();
            owner.teleport(world.getSpawnLocation());
            var other = server.addPlayer();
            other.teleport(world.getSpawnLocation());
            ZombieMock zombie = (ZombieMock) world.spawnEntity(owner.getLocation(), EntityType.ZOMBIE);
            UUID sessionId = UUID.randomUUID();
            var query = new InMemoryEncounterSessionQuery();
            var running = session(sessionId, owner.getUniqueId(), zombie.getUniqueId(), EncounterSessionState.RUNNING, EncounterId.of("forest"));
            query.put(running);
            var sessionKey = new NamespacedKey(plugin, "encounter_session");
            var encounterKey = new NamespacedKey(plugin, "encounter_id");
            zombie.getPersistentDataContainer().set(sessionKey, PersistentDataType.STRING, sessionId.toString());
            zombie.getPersistentDataContainer().set(encounterKey, PersistentDataType.STRING, "forest");
            server.getPluginManager().registerEvents(new EncounterTargetListener(plugin, query), plugin);

            // Act
            var event = new EntityTargetLivingEntityEvent(zombie, other, EntityTargetEvent.TargetReason.CLOSEST_PLAYER);
            server.getPluginManager().callEvent(event);

            // Assert
            assertThat(event.getTarget()).isSameAs(owner);

            // Arrange
            var otherWorld = server.addSimpleWorld("other");
            owner.teleport(otherWorld.getSpawnLocation());

            // Act
            var elsewhere = new EntityTargetLivingEntityEvent(zombie, other, EntityTargetEvent.TargetReason.CLOSEST_PLAYER);
            server.getPluginManager().callEvent(elsewhere);

            // Assert
            assertThat(elsewhere.getTarget()).isNull();

            // Arrange
            owner.teleport(world.getSpawnLocation());
            query.clear();
            query.put(session(sessionId, owner.getUniqueId(), zombie.getUniqueId(), EncounterSessionState.STOPPING, EncounterId.of("forest")));

            // Act
            var stopping = new EntityTargetLivingEntityEvent(zombie, other, EntityTargetEvent.TargetReason.CLOSEST_PLAYER);
            server.getPluginManager().callEvent(stopping);

            // Assert
            assertThat(stopping.getTarget()).isNull();
        }
    }

    @Nested
    class LifecycleListener {

        @Test
        void reportsEnemyRemovalAndStopsSessionsWhenPlayerDies() {
            // Arrange
            var world = server.addSimpleWorld("world");
            var player = server.addPlayer();
            player.teleport(world.getSpawnLocation());
            ZombieMock zombie = (ZombieMock) world.spawnEntity(player.getLocation(), EntityType.ZOMBIE);
            var query = new InMemoryEncounterSessionQuery();
            UUID sessionId = UUID.randomUUID();
            query.put(session(sessionId, player.getUniqueId(), zombie.getUniqueId(), EncounterSessionState.RUNNING, EncounterId.of("forest")));
            var control = new RecordingEncounterSessionControl();
            var listener = new EncounterLifecycleListener(control, query);
            server.getPluginManager().registerEvents(listener, plugin);

            // Act
            server.getPluginManager().callEvent(new EntityDeathEvent(zombie,
                    DamageSource.builder(DamageType.GENERIC).build(), java.util.List.of(), 0));
            server.getPluginManager().callEvent(new EntityRemoveEvent(zombie, EntityRemoveEvent.Cause.DEATH));
            server.getPluginManager().callEvent(new EntityRemoveEvent(zombie, EntityRemoveEvent.Cause.DESPAWN));
            server.getPluginManager().callEvent(new PlayerDeathEvent(player,
                    DamageSource.builder(DamageType.GENERIC).build(), java.util.List.of(), 0,
                    net.kyori.adventure.text.Component.empty(), true));

            // Assert
            // PlayerDeathEvent is also an EntityDeathEvent, so both deaths pass through the neutral
            // enemy-death listener; the session service ignores the unregistered player UUID.
            assertThat(control.defeated()).containsExactly(zombie.getUniqueId(), player.getUniqueId());
            assertThat(control.removed()).containsExactly(
                    new RecordingEncounterSessionControl.Removed(zombie.getUniqueId(), "DESPAWN"));
            assertThat(control.stopped()).containsExactly(sessionId);
        }
    }
}
