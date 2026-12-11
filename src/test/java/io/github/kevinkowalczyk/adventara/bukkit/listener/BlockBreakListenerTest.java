package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound.PlacedBlockRecorder;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;
import io.github.kevinkowalczyk.adventara.gameplay.bukkit.adapter.BukkitBlockSourceFactory;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.BlockSkillRewardQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.block.BlockBreakHandlerRegistry;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BlockBreakListenerTest {

    private static final int MAXIMUM_CROP_AGE = 7;
    private static final int IMMATURE_CROP_AGE = MAXIMUM_CROP_AGE - 1;
    private static final WorldId WORLD_ID = WorldId.of(UUID.fromString("2d114bec-f599-47a9-85b8-c17cf80f8f36"));

    @Mock
    private BlockBreakEventPublisher eventPublisher;

    @Mock
    private PlacedBlockRecorder placedBlocks;

    @Mock
    private BlockBreakHandlerRegistry handlerRegistry;

    @Mock
    private BlockSkillRewardQuery skillRewards;

    @Mock
    private BukkitBlockSourceFactory sourceFactory;

    @Mock
    private BlockBreakEvent event;

    @Mock
    private Block block;

    @Mock
    private Ageable ageable;

    @Mock
    private World world;

    @Mock
    private Player player;

    private BlockBreakListener listener;

    @BeforeEach
    void setUp() {
        listener = new BlockBreakListener(eventPublisher, placedBlocks, handlerRegistry, sourceFactory, skillRewards);
        when(event.getBlock()).thenReturn(block);
    }

    @Nested
    class ImmatureCrops {

        @ParameterizedTest(name = "does not publish break event for immature {0}")
        @EnumSource(value = Material.class, names = {"WHEAT", "CARROTS", "POTATOES", "BEETROOTS", "NETHER_WART"})
        void areIgnored(Material crop) {
            // Arrange
            configureCrop(crop, IMMATURE_CROP_AGE);

            // Act
            listener.onBlockBreak(event);

            // Assert
            assertThat(mockingDetails(eventPublisher).getInvocations())
                    .as("breaking an immature crop should not publish a progression event")
                    .isEmpty();
        }
    }

    @Nested
    class FullyGrownCrops {

        @ParameterizedTest(name = "publishes break event for fully grown {0}")
        @EnumSource(value = Material.class, names = {"WHEAT", "CARROTS", "POTATOES", "BEETROOTS", "NETHER_WART"})
        void arePublished(Material crop) {
            // Arrange
            configureCrop(crop, MAXIMUM_CROP_AGE);
            configureMappedBlock(crop);

            // Act
            listener.onBlockBreak(event);

            // Assert
            assertThat(mockingDetails(eventPublisher).getInvocations())
                    .as("breaking a fully grown crop should publish exactly one progression event")
                    .hasSize(1);
        }
    }

    @Nested
    class Snapshot {

        @Test
        void publishesTheOriginalSnapshotAfterAHandlerChangesTheBlock() {
            // Arrange
            var currentMaterial = new AtomicReference<>(Material.OAK_LOG);
            when(block.getType()).thenAnswer(ignored -> currentMaterial.get());
            configureMappedBlock(Material.OAK_LOG);
            var original = new BlockSource(BlockKey.minecraft("oak_log"), false, false);
            doAnswer(ignored -> {
                currentMaterial.set(Material.AIR);
                return null;
            }).when(handlerRegistry).handle(eq(player), eq(block), any());

            // Act
            listener.onBlockBreak(event);

            // Assert
            assertThat(currentMaterial.get()).isEqualTo(Material.AIR);
            verify(sourceFactory).capture(Material.OAK_LOG);
            verify(eventPublisher).publish(player, original);
            verifyNoMoreInteractions(sourceFactory, eventPublisher);
        }
    }

    @Nested
    class SkillReward {

        @Test
        void stillPublishesQuestProgressWithoutASkillReward() {
            // Arrange
            when(block.getType()).thenReturn(Material.DIRT);
            configureMappedBlock(Material.DIRT);
            var source = new BlockSource(BlockKey.minecraft("dirt"), false, false);
            when(skillRewards.resolve(source)).thenReturn(Optional.empty());

            // Act
            listener.onBlockBreak(event);

            // Assert
            verifyNoInteractions(handlerRegistry);
            verify(eventPublisher).publish(player, source);
        }
    }

    private void configureCrop(Material crop, int age) {
        when(block.getType()).thenReturn(crop);
        when(block.getBlockData()).thenReturn(ageable);
        when(ageable.getAge()).thenReturn(age);
        when(ageable.getMaximumAge()).thenReturn(MAXIMUM_CROP_AGE);
    }

    private void configureMappedBlock(Material material) {
        var source = new BlockSource(BlockKey.minecraft(material.name().toLowerCase(java.util.Locale.ROOT)), false, false);
        when(block.getWorld()).thenReturn(world);
        when(world.getUID()).thenReturn(WORLD_ID.value());
        when(block.getX()).thenReturn(-17);
        when(block.getY()).thenReturn(64);
        when(block.getZ()).thenReturn(31);
        when(placedBlocks.broken(new BlockPosition(WORLD_ID, -17, 64, 31)))
                .thenReturn(BlockPlacementStatus.NATURAL);
        when(event.getPlayer()).thenReturn(player);
        when(sourceFactory.capture(material)).thenReturn(source);
        when(skillRewards.resolve(source)).thenReturn(Optional.of(
                new SkillExperienceReward(SkillType.FARMING, 2)));
    }
}
