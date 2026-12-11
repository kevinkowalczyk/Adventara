package io.github.kevinkowalczyk.adventara.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.gameplay.bukkit.adapter.BukkitBlockSourceFactory;
import io.github.kevinkowalczyk.adventara.gameplay.bukkit.adapter.BukkitEnemyKeyFactory;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.damage.BlockDamageHandlerRegistry;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.EntityDamageHandlerRegistry;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.strategy.DamageEffect;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.FixedBlockSkillRewardQuery;
import io.github.kevinkowalczyk.adventara.testsupport.QuietDamageFeedbackService;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDamageModifier;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingGameplayActionRecorder;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;

class GameplayListenerMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class BlockDamage {

        @Test
        void capturesTheActualBlockSnapshotBeforeQueryingTheRewardPort() {
            // Arrange
            var world = server.addSimpleWorld("world");
            PlayerMock player = server.addPlayer();
            player.teleport(world.getSpawnLocation());
            var block = world.getBlockAt(4, 64, 8);
            block.setType(Material.OAK_LOG);
            var rewards = new FixedBlockSkillRewardQuery(new SkillExperienceReward(SkillType.WOODCUTTING, 3));
            var listener = new BlockDamageListener(new BlockDamageHandlerRegistry(List.of()),
                    new BukkitBlockSourceFactory(), rewards);
            server.getPluginManager().registerEvents(listener, plugin);

            // Act
            server.getPluginManager().callEvent(new BlockDamageEvent(player, block, player.getInventory().getItemInMainHand(), false));

            // Assert
            assertThat(rewards.sources()).hasSize(1);
            assertThat(rewards.sources().getFirst().key()).isEqualTo(BlockKey.minecraft("oak_log"));
            assertThat(rewards.sources().getFirst().log()).isTrue();
        }
    }

    @Nested
    class EntityDamage {

        @Test
        void ignoresNonPlayerDamagersAndAppliesRegistryDamageForPlayers() {
            // Arrange
            var world = server.addSimpleWorld("world");
            PlayerMock player = server.addPlayer();
            player.teleport(world.getSpawnLocation());
            ZombieMock zombie = (ZombieMock) world.spawnEntity(player.getLocation(), EntityType.ZOMBIE);
            RecordingDamageModifier modifier = new RecordingDamageModifier(2.5);
            EntityDamageHandlerRegistry registry = new EntityDamageHandlerRegistry(List.of(modifier), List.<DamageEffect>of());
            var quietFeedback = new QuietDamageFeedbackService(plugin);
            server.getPluginManager().registerEvents(new EntityDamageListener(registry, quietFeedback), plugin);
            EntityDamageByEntityEvent nonPlayer = new EntityDamageByEntityEvent(
                    zombie, player, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 2.0);

            // Act
            server.getPluginManager().callEvent(nonPlayer);

            // Assert
            assertThat(nonPlayer.getDamage()).isEqualTo(2.0);
            assertThat(modifier.modifications()).isEmpty();

            // Arrange
            EntityDamageByEntityEvent playerDamage = new EntityDamageByEntityEvent(
                    player, zombie, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 3.0);

            // Act
            server.getPluginManager().callEvent(playerDamage);

            // Assert
            assertThat(playerDamage.getDamage()).isEqualTo(5.5);
            assertThat(playerDamage.isCancelled()).isFalse();
            assertThat(modifier.modifications()).containsExactly(new RecordingDamageModifier.Modification(
                    player.getUniqueId(), zombie.getUniqueId(), 3.0, 5.5));
        }
    }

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
