package io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;
import io.github.kevinkowalczyk.adventara.bukkit.listener.BlockBreakEventPublisher;
import io.github.kevinkowalczyk.adventara.gameplay.bukkit.adapter.BukkitBlockSourceFactory;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.block.mining.MiningBlockHandler;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.block.woodcutting.TreeFellingService;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.block.woodcutting.WoodcuttingBlockHandler;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.damage.mining.SuperBreakerHandler;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.model.DamageContext;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.strategy.CriticalStrikeHandler;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.strategy.LifestealEffect;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.FakePlacedBlockQuery;
import io.github.kevinkowalczyk.adventara.testsupport.FixedAbilityCheckQuery;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingGameplayActionRecorder;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.List;
import java.util.Random;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Item;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SkillGameplayHandlersMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class Mining {

        @Test
        void doubleDropAndSuperBreakerOperateOnMockWorldBlocks() {
            // Arrange
            var player = server.addPlayer("Miner");
            var world = server.addSimpleWorld("mining-world");
            world.loadChunk(0, 0);
            var ore = world.getBlockAt(2, 64, 2);
            ore.setType(Material.DIAMOND_ORE);
            ((org.mockbukkit.mockbukkit.block.BlockMock) ore)
                    .setDrops(List.of(new ItemStack(Material.DIAMOND)));
            player.getInventory().setItemInMainHand(new ItemStack(Material.DIAMOND_PICKAXE));
            var abilities = new FixedAbilityCheckQuery()
                    .chanceSucceeds(true).active(AbilityType.SUPER_BREAKER);
            var recorder = new RecordingGameplayActionRecorder();
            var publisher = new BlockBreakEventPublisher(new BukkitBlockSourceFactory(), recorder);
            MiningBlockHandler mining = new MiningBlockHandler(abilities);

            // Act
            boolean miningSupports = mining.supports(new SkillExperienceReward(SkillType.MINING, 1));
            mining.handle(player, ore, new SkillExperienceReward(SkillType.MINING, 1));

            // Assert
            assertThat(miningSupports).isTrue();
            assertThat(world.getEntities().stream().filter(Item.class::isInstance)).hasSize(1);

            // Arrange
            var secondOre = world.getBlockAt(3, 64, 2);
            secondOre.setType(Material.DIAMOND_ORE);
            SuperBreakerHandler breaker = new SuperBreakerHandler(abilities, publisher);

            // Act
            boolean breakerSupports = breaker.supports(player, new SkillExperienceReward(SkillType.MINING, 1));
            breaker.handle(player, secondOre, new SkillExperienceReward(SkillType.MINING, 1));

            // Assert
            assertThat(breakerSupports).isTrue();
            assertThat(secondOre.getType()).isEqualTo(Material.AIR);
            assertThat(recorder.blockBreaks()).hasSize(1);
        }
    }

    @Nested
    class Woodcutting {

        @Test
        void fellsOnlyNaturalNeighborLogsWithoutChangingTheOriginalBlock() {
            // Arrange
            var player = server.addPlayer("Logger");
            var world = server.addSimpleWorld("forest");
            world.loadChunk(0, 0);
            player.getInventory().setItemInMainHand(new ItemStack(Material.WOODEN_AXE));
            var root = world.getBlockAt(0, 64, 0);
            var trunk = world.getBlockAt(0, 65, 0);
            root.setType(Material.OAK_LOG);
            trunk.setType(Material.OAK_LOG);
            var recorder = new RecordingGameplayActionRecorder();
            var publisher = new BlockBreakEventPublisher(new BukkitBlockSourceFactory(), recorder);
            TreeFellingService treeFelling = new TreeFellingService(
                    publisher, new FakePlacedBlockQuery());
            var abilities = new FixedAbilityCheckQuery().active(AbilityType.TREE_FELLER);
            WoodcuttingBlockHandler woodcutting = new WoodcuttingBlockHandler(treeFelling, abilities);

            // Act
            boolean supports = woodcutting.supports(new SkillExperienceReward(SkillType.WOODCUTTING, 1));
            woodcutting.handle(player, root, new SkillExperienceReward(SkillType.WOODCUTTING, 1));

            // Assert
            assertThat(supports).isTrue();
            assertThat(root.getType()).isEqualTo(Material.OAK_LOG);
            assertThat(trunk.getType()).isEqualTo(Material.AIR);
            assertThat(recorder.blockBreaks()).hasSize(1);
            assertThat(recorder.blockBreaks().getFirst().source().key().namespacedKey())
                    .contains("oak_log");
        }

        @Test
        void doesNotCrossPlayerPlacedLogs() {
            // Arrange
            var player = server.addPlayer("Logger");
            var world = server.addSimpleWorld("placed-forest");
            world.loadChunk(0, 0);
            player.getInventory().setItemInMainHand(new ItemStack(Material.WOODEN_AXE));
            var root = world.getBlockAt(0, 64, 0);
            var placed = world.getBlockAt(0, 65, 0);
            var upper = world.getBlockAt(0, 66, 0);
            root.setType(Material.OAK_LOG);
            placed.setType(Material.OAK_LOG);
            upper.setType(Material.OAK_LOG);
            var placedBlocks = new FakePlacedBlockQuery();
            placedBlocks.markPlaced(new BlockPosition(WorldId.of(world.getUID()), 0, 65, 0));
            var publisher = new BlockBreakEventPublisher(new BukkitBlockSourceFactory(),
                    new RecordingGameplayActionRecorder());

            // Act
            new TreeFellingService(publisher, placedBlocks).fellTree(player, root);

            // Assert
            assertThat(placed.getType()).isEqualTo(Material.OAK_LOG);
            assertThat(upper.getType()).isEqualTo(Material.OAK_LOG);
        }

        @Test
        void doubleDropUsesHeldToolOnARealLogBlock() {
            // Arrange
            var player = server.addPlayer("Logger");
            var world = server.addSimpleWorld("double-drop-forest");
            world.loadChunk(0, 0);
            player.getInventory().setItemInMainHand(new ItemStack(Material.WOODEN_AXE));
            var log = world.getBlockAt(1, 64, 1);
            log.setType(Material.OAK_LOG);
            ((org.mockbukkit.mockbukkit.block.BlockMock) log)
                    .setDrops(List.of(new ItemStack(Material.OAK_LOG)));
            var abilities = new FixedAbilityCheckQuery().chanceSucceeds(true);
            var publisher = new BlockBreakEventPublisher(new BukkitBlockSourceFactory(),
                    new RecordingGameplayActionRecorder());
            var felling = new TreeFellingService(publisher, new FakePlacedBlockQuery());

            // Act
            new WoodcuttingBlockHandler(felling, abilities)
                    .handle(player, log, new SkillExperienceReward(SkillType.WOODCUTTING, 1));

            // Assert
            assertThat(world.getEntities().stream().filter(Item.class::isInstance)).hasSize(1);
            assertThat(log.getType()).isEqualTo(Material.OAK_LOG);
        }
    }

    @Nested
    class Lifesteal {

        @Test
        @Disabled("MockBukkit: DisplayMock.setBillboard() is not implemented.")
        void isCappedAndDisplaysHealingFeedback() {
            // Arrange
            var player = server.addPlayer("Fighter");
            player.setHealth(19.0);
            DamageFeedbackService feedback = seededFeedbackService();
            FixedAbilityCheckQuery abilities = new FixedAbilityCheckQuery().chanceSucceeds(true)
                    .value(AbilityType.CRITICAL_DAMAGE, 2.0);
            DamageContext context = new DamageContext(player, player, 5.0);

            // Act
            new LifestealEffect(abilities, feedback).apply(player, context);

            // Assert
            assertThat(player.getHealth())
                    .isEqualTo(player.getAttribute(Attribute.MAX_HEALTH).getValue());
            assertThat(player.getWorld().getEntities().stream().filter(TextDisplay.class::isInstance)
                    .map(TextDisplay.class::cast).map(TextDisplay::text)
                    .map(PlainTextComponentSerializer.plainText()::serialize))
                    .anyMatch(text -> text.contains("+1.0"));
        }

        @Test
        void atMaximumHealthDoesNotOverhealOrSpawnFeedback() {
            // Arrange
            var player = server.addPlayer("FullHealthFighter");
            double maximumHealth = player.getAttribute(Attribute.MAX_HEALTH).getValue();
            player.setHealth(maximumHealth);
            FixedAbilityCheckQuery abilities = new FixedAbilityCheckQuery().chanceSucceeds(true);
            DamageContext context = new DamageContext(player, player, 5.0);

            // Act
            new LifestealEffect(abilities, seededFeedbackService()).apply(player, context);

            // Assert
            assertThat(player.getHealth()).isEqualTo(maximumHealth);
            assertThat(player.getWorld().getEntities()).noneMatch(TextDisplay.class::isInstance);
        }
    }

    @Nested
    class CriticalStrike {

        @Test
        void modifiesRealPlayerDamageContext() {
            // Arrange
            var player = server.addPlayer("CriticalFighter");
            DamageFeedbackService feedback = seededFeedbackService();
            FixedAbilityCheckQuery abilities = new FixedAbilityCheckQuery().chanceSucceeds(true)
                    .value(AbilityType.CRITICAL_DAMAGE, 2.0);
            DamageContext critical = new DamageContext(player, player, 5.0);

            // Act
            new CriticalStrikeHandler(abilities, feedback).modify(player, critical);

            // Assert
            assertThat(critical.getDamage()).isEqualTo(10.0);
            assertThat(critical.isCritical()).isTrue();
        }
    }

    private DamageFeedbackService seededFeedbackService() {
        Random random = new Random(12345L);
        return new DamageFeedbackService(plugin,
                (origin, bound) -> origin + random.nextDouble() * (bound - origin));
    }
}
