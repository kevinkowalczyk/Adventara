package io.github.kevinkowalczyk.adventara.skills.domain.reward;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Preserves vanilla block skill rewards without depending on a platform API. */
public final class VanillaBlockSkillRewards {

    private final Map<BlockKey, Optional<SkillExperienceReward>> rewards = Map.ofEntries(
            reward("oak_log", SkillType.WOODCUTTING, 5),
            reward("spruce_log", SkillType.WOODCUTTING, 7),
            reward("dark_oak_log", SkillType.WOODCUTTING, 8),
            reward("birch_log", SkillType.WOODCUTTING, 8),
            reward("acacia_log", SkillType.WOODCUTTING, 7),
            reward("jungle_log", SkillType.WOODCUTTING, 8),
            reward("crimson_stem", SkillType.WOODCUTTING, 10),
            reward("warped_stem", SkillType.WOODCUTTING, 10),
            reward("oak_leaves", SkillType.WOODCUTTING, 1),
            reward("spruce_leaves", SkillType.WOODCUTTING, 1),
            reward("birch_leaves", SkillType.WOODCUTTING, 1),
            reward("jungle_leaves", SkillType.WOODCUTTING, 1),
            reward("stone", SkillType.MINING, 1),
            reward("cobblestone", SkillType.MINING, 1),
            reward("deepslate", SkillType.MINING, 2),
            Map.entry(BlockKey.minecraft("dirt"), Optional.empty()),
            Map.entry(BlockKey.minecraft("grass_block"), Optional.empty()),
            reward("sand", SkillType.MINING, 1),
            reward("red_sand", SkillType.MINING, 1),
            reward("gravel", SkillType.MINING, 1),
            reward("clay", SkillType.MINING, 2),
            reward("ice", SkillType.MINING, 1),
            reward("packed_ice", SkillType.MINING, 2),
            reward("obsidian", SkillType.MINING, 20),
            reward("crying_obsidian", SkillType.MINING, 25),
            reward("coal_ore", SkillType.MINING, 2),
            reward("deepslate_coal_ore", SkillType.MINING, 3),
            reward("iron_ore", SkillType.MINING, 10),
            reward("deepslate_iron_ore", SkillType.MINING, 12),
            reward("gold_ore", SkillType.MINING, 15),
            reward("deepslate_gold_ore", SkillType.MINING, 17),
            reward("nether_gold_ore", SkillType.MINING, 10),
            reward("diamond_ore", SkillType.MINING, 50),
            reward("deepslate_diamond_ore", SkillType.MINING, 55),
            reward("emerald_ore", SkillType.MINING, 45),
            reward("deepslate_emerald_ore", SkillType.MINING, 50),
            reward("redstone_ore", SkillType.MINING, 8),
            reward("deepslate_redstone_ore", SkillType.MINING, 9),
            reward("lapis_ore", SkillType.MINING, 8),
            reward("deepslate_lapis_ore", SkillType.MINING, 9),
            reward("ancient_debris", SkillType.MINING, 100),
            reward("white_wool", SkillType.FARMING, 1),
            reward("wheat", SkillType.FARMING, 2),
            reward("carrots", SkillType.FARMING, 2),
            reward("potatoes", SkillType.FARMING, 2),
            reward("beetroots", SkillType.FARMING, 2),
            reward("pumpkin", SkillType.FARMING, 3),
            reward("melon", SkillType.FARMING, 3),
            reward("sugar_cane", SkillType.FARMING, 1),
            reward("cactus", SkillType.FARMING, 1),
            reward("nether_wart", SkillType.FARMING, 3),
            reward("red_mushroom", SkillType.FARMING, 2),
            reward("brown_mushroom", SkillType.FARMING, 2)
    );

    /** Lists explicit positive rewards; fallback rules are listed separately. */
    public Map<BlockKey, SkillExperienceReward> entries() {
        return rewards.entrySet().stream()
                .filter(entry -> entry.getValue().isPresent())
                .collect(java.util.stream.Collectors.toUnmodifiableMap(
                        Map.Entry::getKey, entry -> entry.getValue().orElseThrow()));
    }

    public SkillExperienceReward logFallback() {
        return new SkillExperienceReward(SkillType.WOODCUTTING, 1);
    }

    public SkillExperienceReward woolFallback() {
        return new SkillExperienceReward(SkillType.FARMING, 1);
    }

    /**
     * Resolves a captured source without assigning experience or accessing the game world.
     *
     * @param source the non-null source snapshot
     * @return the unscaled reward, or empty for unsupported or unrewarded sources
     * @throws NullPointerException if source is null
     */
    public Optional<SkillExperienceReward> resolve(BlockSource source) {
        Objects.requireNonNull(source, "source");
        Optional<SkillExperienceReward> explicitReward = rewards.get(source.key());
        if (explicitReward != null) {
            return explicitReward;
        }
        if (source.log()) {
            return Optional.of(logFallback());
        }
        if (source.wool()) {
            return Optional.of(woolFallback());
        }
        return Optional.empty();
    }

    /** Creates one explicit positive reward entry for the immutable vanilla table. */
    private static Map.Entry<BlockKey, Optional<SkillExperienceReward>> reward(
            String path, SkillType skillType, int xp) {
        return Map.entry(BlockKey.minecraft(path),
                Optional.of(new SkillExperienceReward(skillType, xp)));
    }
}
