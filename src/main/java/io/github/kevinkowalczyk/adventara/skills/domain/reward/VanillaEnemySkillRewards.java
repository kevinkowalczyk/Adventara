package io.github.kevinkowalczyk.adventara.skills.domain.reward;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Preserves vanilla enemy skill rewards without depending on a platform API. */
public final class VanillaEnemySkillRewards {

    private final Map<EnemyKey, Optional<SkillExperienceReward>> rewards = Map.ofEntries(
            reward("zombie", SkillType.COMBAT, 2),
            reward("zombified_piglin", SkillType.COMBAT, 3),
            reward("piglin", SkillType.COMBAT, 4),
            reward("husk", SkillType.COMBAT, 3),
            reward("skeleton", SkillType.COMBAT, 5),
            reward("stray", SkillType.COMBAT, 6),
            reward("wither_skeleton", SkillType.COMBAT, 12),
            reward("spider", SkillType.COMBAT, 3),
            reward("cave_spider", SkillType.COMBAT, 4),
            reward("creeper", SkillType.COMBAT, 4),
            reward("enderman", SkillType.COMBAT, 8),
            reward("endermite", SkillType.COMBAT, 1),
            reward("silverfish", SkillType.COMBAT, 1),
            reward("witch", SkillType.COMBAT, 6),
            reward("slime", SkillType.COMBAT, 2),
            reward("magma_cube", SkillType.COMBAT, 3),
            reward("blaze", SkillType.COMBAT, 10),
            reward("ghast", SkillType.COMBAT, 15),
            reward("hoglin", SkillType.COMBAT, 5),
            reward("drowned", SkillType.COMBAT, 4),
            reward("phantom", SkillType.COMBAT, 5),
            reward("guardian", SkillType.COMBAT, 8),
            reward("elder_guardian", SkillType.COMBAT, 40),
            reward("shulker", SkillType.COMBAT, 10),
            reward("vex", SkillType.COMBAT, 3),
            reward("vindicator", SkillType.COMBAT, 6),
            reward("evoker", SkillType.COMBAT, 12),
            reward("pillager", SkillType.COMBAT, 5),
            reward("ravager", SkillType.COMBAT, 20),
            reward("warden", SkillType.COMBAT, 100),
            reward("wither", SkillType.COMBAT, 150),
            reward("ender_dragon", SkillType.COMBAT, 500),
            Map.entry(EnemyKey.minecraft("cow"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("pig"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("sheep"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("chicken"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("rabbit"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("horse"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("wolf"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("cat"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("villager"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("bee"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("fox"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("panda"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("turtle"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("dolphin"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("squid"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("polar_bear"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("llama"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("parrot"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("ocelot"), Optional.empty()),
            Map.entry(EnemyKey.minecraft("mooshroom"), Optional.empty())
    );

    /** Lists explicit positive rewards; fallback rules are listed separately. */
    public Map<EnemyKey, SkillExperienceReward> entries() {
        return rewards.entrySet().stream()
                .filter(entry -> entry.getValue().isPresent())
                .collect(java.util.stream.Collectors.toUnmodifiableMap(
                        Map.Entry::getKey, entry -> entry.getValue().orElseThrow()));
    }

    /**
     * Resolves a captured source without assigning experience or accessing the game world.
     *
     * @param source the non-null source snapshot
     * @return the unscaled reward, or empty for unsupported or unrewarded sources
     * @throws NullPointerException if source is null
     */
    public Optional<SkillExperienceReward> resolve(EnemyKey source) {
        Objects.requireNonNull(source, "source");
        return rewards.getOrDefault(source, Optional.empty());
    }

    /** Creates one explicit positive reward entry for the immutable vanilla table. */
    private static Map.Entry<EnemyKey, Optional<SkillExperienceReward>> reward(
            String path, SkillType skillType, int xp) {
        return Map.entry(EnemyKey.minecraft(path),
                Optional.of(new SkillExperienceReward(skillType, xp)));
    }
}
