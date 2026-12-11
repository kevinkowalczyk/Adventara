package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;
import io.github.kevinkowalczyk.adventara.gameplay.bukkit.adapter.BukkitBlockSourceFactory;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.block.BlockBreakHandlerRegistry;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.FixedBlockSkillRewardQuery;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingGameplayActionRecorder;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingPlacedBlockRecorder;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.block.data.Ageable;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;

class BlockHarvestListenersMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class BlockBreak {

        @ParameterizedTest
        @EnumSource(value = Material.class, names = {"WHEAT", "CARROTS", "POTATOES", "BEETROOTS", "NETHER_WART"})
        void ignoresImmatureCrops(Material crop) {
            // Arrange
            var world = server.addSimpleWorld("world");
            var player = server.addPlayer();
            player.teleport(world.getSpawnLocation());
            var placed = new RecordingPlacedBlockRecorder();
            var actions = new RecordingGameplayActionRecorder();
            var sourceFactory = new BukkitBlockSourceFactory();
            var rewards = new FixedBlockSkillRewardQuery(new SkillExperienceReward(SkillType.FARMING, 2));
            var block = cropAt(world, crop, 3, 64, 2, 0);
            registerBreakListener(placed, actions, sourceFactory, rewards);

            // Act
            server.getPluginManager().callEvent(new BlockBreakEvent(block, player));

            // Assert
            assertThat(placed.brokenCalls()).isEmpty();
            assertThat(actions.blockBreaks()).isEmpty();
            assertThat(rewards.sources()).isEmpty();
        }

        @ParameterizedTest
        @EnumSource(value = Material.class, names = {"WHEAT", "CARROTS", "POTATOES", "BEETROOTS", "NETHER_WART"})
        void reportsFullyGrownNaturalCrops(Material crop) {
            // Arrange
            var world = server.addSimpleWorld("world");
            var player = server.addPlayer();
            player.teleport(world.getSpawnLocation());
            var placed = new RecordingPlacedBlockRecorder();
            var actions = new RecordingGameplayActionRecorder();
            var sourceFactory = new BukkitBlockSourceFactory();
            var rewards = new FixedBlockSkillRewardQuery(new SkillExperienceReward(SkillType.FARMING, 2));
            var block = cropAt(world, crop, 3, 64, 2, -1);
            registerBreakListener(placed, actions, sourceFactory, rewards);

            // Act
            server.getPluginManager().callEvent(new BlockBreakEvent(block, player));

            // Assert
            assertThat(placed.brokenCalls()).containsExactly(new BlockPosition(WorldId.of(world.getUID()), 3, 64, 2));
            assertThat(actions.blockBreaks()).hasSize(1);
            assertThat(actions.blockBreaks().getFirst().source().key())
                    .isEqualTo(new BlockKey("minecraft:" + crop.name().toLowerCase(java.util.Locale.ROOT)));
            assertThat(rewards.sources()).hasSize(1);
        }
    }

    @Nested
    class BlockPlace {

        @Test
        void tracksOrdinaryBlocksButSkipsCropAndCancelledEvents() {
            // Arrange
            var world = server.addSimpleWorld("world");
            var player = server.addPlayer();
            player.teleport(world.getSpawnLocation());
            var placed = new RecordingPlacedBlockRecorder();
            server.getPluginManager().registerEvents(new BlockPlaceListener(placed), plugin);
            var stone = world.getBlockAt(1, 64, 1);
            var wheat = world.getBlockAt(2, 64, 2);

            // Act
            stone.setType(Material.STONE);
            server.getPluginManager().callEvent(place(stone, Material.STONE, player));
            wheat.setType(Material.WHEAT);
            server.getPluginManager().callEvent(place(wheat, Material.WHEAT_SEEDS, player));
            var cancelledBlock = world.getBlockAt(3, 64, 3);
            cancelledBlock.setType(Material.STONE);
            var cancelled = place(cancelledBlock, Material.STONE, player);
            cancelled.setCancelled(true);
            server.getPluginManager().callEvent(cancelled);

            // Assert
            assertThat(placed.placedCalls()).containsExactly(new BlockPosition(WorldId.of(world.getUID()), 1, 64, 1));
        }
    }

    private void registerBreakListener(RecordingPlacedBlockRecorder placed,
                                      RecordingGameplayActionRecorder actions,
                                      BukkitBlockSourceFactory sourceFactory,
                                      FixedBlockSkillRewardQuery rewards) {
        var listener = new BlockBreakListener(new BlockBreakEventPublisher(sourceFactory, actions), placed,
                new BlockBreakHandlerRegistry(List.of()), sourceFactory, rewards);
        server.getPluginManager().registerEvents(listener, plugin);
    }

    private static org.bukkit.block.Block cropAt(org.bukkit.World world, Material type,
                                                  int x, int y, int z, int age) {
        var block = world.getBlockAt(x, y, z);
        block.setType(type);
        Ageable data = (Ageable) block.getBlockData();
        data.setAge(age < 0 ? data.getMaximumAge() : age);
        block.setBlockData(data);
        return block;
    }

    private static BlockPlaceEvent place(org.bukkit.block.Block block, Material item,
                                         org.bukkit.entity.Player player) {
        return new BlockPlaceEvent(block, block.getState(), block,
                new org.bukkit.inventory.ItemStack(item), player, true);
    }
}
