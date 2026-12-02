package io.github.kevinkowalczyk.adventara.quest.rewards.domain;

import java.util.Objects;

/**
 * @param key namespaced enchantment key, e.g. {@code minecraft:sharpness}
 * @param level positive level; it may exceed the vanilla maximum
 */
public record RewardItemEnchantment(String key, int level) {

    public RewardItemEnchantment {
        Objects.requireNonNull(key, "key");
        if (level < 1) {
            throw new IllegalArgumentException("Enchantment level must be positive");
        }
    }
}
