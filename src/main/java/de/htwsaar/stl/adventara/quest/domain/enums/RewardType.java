package de.htwsaar.stl.adventara.quest.domain.enums;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

public enum RewardType {
    MONEY,
    BREAD,
    FISH,
    STEAK,
    IRON_INGOT,
    EMERALD,
    DIAMOND,
    EXCALIBUR,
    SKILL_XP_MINING,
    SKILL_XP_WOODCUTTING,
    SKILL_XP_COMBAT,
    SKILL_XP_FARMING;

    /** Built-in rewards are granted without a definition in {@code rewards.yml}. */
    public boolean isBuiltIn() {
        return this == MONEY || name().startsWith("SKILL_XP_");
    }

    /** @return the built-in reward with this name in any case, if there is one */
    public static Optional<RewardType> builtIn(String name) {
        String normalized = name.strip().toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(RewardType::isBuiltIn)
                .filter(type -> type.name().equals(normalized))
                .findFirst();
    }
}
