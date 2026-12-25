package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.GameplaySourceCatalog;
import java.util.Set;

/** Explicit platform fixtures for tests running without Minecraft registries. */
public record TestGameplaySourceCatalog(
        Set<BlockKey> blocks, Set<EnemyKey> enemies, Set<BlockTagKey> tags
) implements GameplaySourceCatalog {

    public TestGameplaySourceCatalog {
        blocks = Set.copyOf(blocks);
        enemies = Set.copyOf(enemies);
        tags = Set.copyOf(tags);
    }

    public TestGameplaySourceCatalog(Set<BlockKey> blocks, Set<EnemyKey> enemies) {
        this(blocks, enemies, Set.of(BlockTagKey.minecraft("logs"), BlockTagKey.minecraft("wool")));
    }

    /** Returns the known definitions used by the shared example-content fixtures. */
    public static TestGameplaySourceCatalog vanilla() {
        return new TestGameplaySourceCatalog(
            Set.of(
                BlockKey.minecraft("acacia_log"),
                BlockKey.minecraft("ancient_debris"),
                BlockKey.minecraft("beetroots"),
                BlockKey.minecraft("birch_leaves"),
                BlockKey.minecraft("birch_log"),
                BlockKey.minecraft("brown_mushroom"),
                BlockKey.minecraft("cactus"),
                BlockKey.minecraft("carrots"),
                BlockKey.minecraft("clay"),
                BlockKey.minecraft("coal_ore"),
                BlockKey.minecraft("cobblestone"),
                BlockKey.minecraft("crimson_stem"),
                BlockKey.minecraft("crying_obsidian"),
                BlockKey.minecraft("dark_oak_log"),
                BlockKey.minecraft("deepslate"),
                BlockKey.minecraft("deepslate_coal_ore"),
                BlockKey.minecraft("deepslate_diamond_ore"),
                BlockKey.minecraft("deepslate_emerald_ore"),
                BlockKey.minecraft("deepslate_gold_ore"),
                BlockKey.minecraft("deepslate_iron_ore"),
                BlockKey.minecraft("deepslate_lapis_ore"),
                BlockKey.minecraft("deepslate_redstone_ore"),
                BlockKey.minecraft("diamond_ore"),
                BlockKey.minecraft("dirt"),
                BlockKey.minecraft("emerald_ore"),
                BlockKey.minecraft("glass"),
                BlockKey.minecraft("gold_ore"),
                BlockKey.minecraft("grass_block"),
                BlockKey.minecraft("gravel"),
                BlockKey.minecraft("ice"),
                BlockKey.minecraft("iron_ore"),
                BlockKey.minecraft("jungle_leaves"),
                BlockKey.minecraft("jungle_log"),
                BlockKey.minecraft("lapis_ore"),
                BlockKey.minecraft("melon"),
                BlockKey.minecraft("nether_gold_ore"),
                BlockKey.minecraft("nether_wart"),
                BlockKey.minecraft("oak_leaves"),
                BlockKey.minecraft("oak_log"),
                BlockKey.minecraft("obsidian"),
                BlockKey.minecraft("packed_ice"),
                BlockKey.minecraft("potatoes"),
                BlockKey.minecraft("pumpkin"),
                BlockKey.minecraft("red_mushroom"),
                BlockKey.minecraft("red_sand"),
                BlockKey.minecraft("redstone_ore"),
                BlockKey.minecraft("sand"),
                BlockKey.minecraft("spruce_leaves"),
                BlockKey.minecraft("spruce_log"),
                BlockKey.minecraft("stone"),
                BlockKey.minecraft("sugar_cane"),
                BlockKey.minecraft("warped_stem"),
                BlockKey.minecraft("wheat"),
                BlockKey.minecraft("white_wool")),
            Set.of(
                EnemyKey.minecraft("bat"),
                EnemyKey.minecraft("bee"),
                EnemyKey.minecraft("blaze"),
                EnemyKey.minecraft("cat"),
                EnemyKey.minecraft("cave_spider"),
                EnemyKey.minecraft("chicken"),
                EnemyKey.minecraft("cow"),
                EnemyKey.minecraft("creeper"),
                EnemyKey.minecraft("dolphin"),
                EnemyKey.minecraft("drowned"),
                EnemyKey.minecraft("elder_guardian"),
                EnemyKey.minecraft("ender_dragon"),
                EnemyKey.minecraft("enderman"),
                EnemyKey.minecraft("endermite"),
                EnemyKey.minecraft("evoker"),
                EnemyKey.minecraft("fox"),
                EnemyKey.minecraft("ghast"),
                EnemyKey.minecraft("guardian"),
                EnemyKey.minecraft("hoglin"),
                EnemyKey.minecraft("horse"),
                EnemyKey.minecraft("husk"),
                EnemyKey.minecraft("llama"),
                EnemyKey.minecraft("magma_cube"),
                EnemyKey.minecraft("mooshroom"),
                EnemyKey.minecraft("ocelot"),
                EnemyKey.minecraft("panda"),
                EnemyKey.minecraft("parrot"),
                EnemyKey.minecraft("phantom"),
                EnemyKey.minecraft("pig"),
                EnemyKey.minecraft("piglin"),
                EnemyKey.minecraft("pillager"),
                EnemyKey.minecraft("polar_bear"),
                EnemyKey.minecraft("rabbit"),
                EnemyKey.minecraft("ravager"),
                EnemyKey.minecraft("sheep"),
                EnemyKey.minecraft("shulker"),
                EnemyKey.minecraft("silverfish"),
                EnemyKey.minecraft("skeleton"),
                EnemyKey.minecraft("slime"),
                EnemyKey.minecraft("spider"),
                EnemyKey.minecraft("squid"),
                EnemyKey.minecraft("stray"),
                EnemyKey.minecraft("turtle"),
                EnemyKey.minecraft("vex"),
                EnemyKey.minecraft("villager"),
                EnemyKey.minecraft("vindicator"),
                EnemyKey.minecraft("warden"),
                EnemyKey.minecraft("witch"),
                EnemyKey.minecraft("wither"),
                EnemyKey.minecraft("wither_skeleton"),
                EnemyKey.minecraft("wolf"),
                EnemyKey.minecraft("zombie"),
                EnemyKey.minecraft("zombified_piglin")),
            Set.of(
                BlockTagKey.minecraft("coal_ores"),
                BlockTagKey.minecraft("diamond_ores"),
                BlockTagKey.minecraft("emerald_ores"),
                BlockTagKey.minecraft("gold_ores"),
                BlockTagKey.minecraft("iron_ores"),
                BlockTagKey.minecraft("lapis_ores"),
                BlockTagKey.minecraft("leaves"),
                BlockTagKey.minecraft("logs"),
                BlockTagKey.minecraft("redstone_ores"),
                BlockTagKey.minecraft("wool")));
    }

    @Override
    public boolean supportsBlock(BlockKey key) {
        return blocks.contains(key);
    }

    @Override
    public boolean supportsEnemy(EnemyKey key) {
        return enemies.contains(key);
    }

    @Override
    public boolean supportsBlockTag(BlockTagKey key) {
        return tags.contains(key);
    }

    @Override
    public Set<BlockKey> blockKeys() {
        return blocks;
    }

    @Override
    public Set<EnemyKey> enemyKeys() {
        return enemies;
    }

    @Override
    public Set<BlockTagKey> blockTags() {
        return tags;
    }
}
