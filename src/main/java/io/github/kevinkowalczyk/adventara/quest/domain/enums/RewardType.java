package io.github.kevinkowalczyk.adventara.quest.domain.enums;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** Rewards granted without a definition in {@code rewards.yml}; their names are reserved there. */
public enum RewardType {
    MONEY,
    SKILL_XP_MINING,
    SKILL_XP_WOODCUTTING,
    SKILL_XP_COMBAT,
    SKILL_XP_FARMING;

    /** @return the built-in reward with this name in any case, if there is one */
    public static Optional<RewardType> builtIn(String name) {
        String normalized = name.strip().toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(type -> type.name().equals(normalized))
                .findFirst();
    }
}
