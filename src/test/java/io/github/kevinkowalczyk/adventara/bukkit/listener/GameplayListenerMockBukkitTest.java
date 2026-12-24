package io.github.kevinkowalczyk.adventara.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.gameplay.bukkit.adapter.BukkitEnemyKeyFactory;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingGameplayActionRecorder;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;

class GameplayListenerMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class PlayerKill {

        @Test
        void capturesTheKillerEnemyAndDeathLocation() {
            // Arrange
            var world = server.addSimpleWorld("world");
            PlayerMock player = server.addPlayer();
            player.teleport(world.getSpawnLocation());
            ZombieMock zombie = (ZombieMock) world.spawnEntity(new org.bukkit.Location(world, 17, 70, -9), EntityType.ZOMBIE);
            RecordingGameplayActionRecorder recorder = new RecordingGameplayActionRecorder();
            PlayerKillListener listener = new PlayerKillListener(recorder, new BukkitEnemyKeyFactory());
            server.getPluginManager().registerEvents(listener, plugin);

            // Act
            zombie.simulateDamage(100.0, player);

            // Assert
            assertThat(recorder.entityKills()).hasSize(1);
            assertThat(recorder.entityKills().getFirst().player()).isEqualTo(player.getUniqueId());
            assertThat(recorder.entityKills().getFirst().source()).isEqualTo(EnemyKey.minecraft("zombie"));
            assertThat(recorder.entityKills().getFirst().position().worldName()).isEqualTo("world");
            assertThat(recorder.entityKills().getFirst().position().x()).isEqualTo(17.0);
            assertThat(recorder.entityKills().getFirst().position().z()).isEqualTo(-9.0);
        }

        @Test
        void recordsNoGameplayProgressForADeathWithoutAPlayerKiller() {
            // Arrange
            var world = server.addSimpleWorld("world");
            ZombieMock zombie = (ZombieMock) world.spawnEntity(world.getSpawnLocation(), EntityType.ZOMBIE);
            RecordingGameplayActionRecorder recorder = new RecordingGameplayActionRecorder();
            server.getPluginManager().registerEvents(new PlayerKillListener(recorder, new BukkitEnemyKeyFactory()), plugin);

            // Act
            zombie.simulateDamage(100.0, (org.bukkit.entity.Entity) null);

            // Assert
            assertThat(recorder.entityKills()).isEmpty();
        }
    }
}
