package de.htwsaar.stl.adventara.encounters.domain.model;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/** A typed entity target and the positive number of enemies configured for a wave. */
public record EncounterEnemy(QuestTargetType target, int amount) {
    private static final Set<QuestTargetType> ENTITY_TARGETS = Set.copyOf(
            EnumSet.range(QuestTargetType.GOBLIN, QuestTargetType.MUSHROOM_COW)
    );

    public EncounterEnemy {
        Objects.requireNonNull(target, "target");
        if (!supportsTarget(target)) {
            throw new IllegalArgumentException(
                    "Encounter target must represent an entity: " + target);
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Enemy amount must be positive");
        }
    }

    /**
     * Checks the existing semantic entity targets without consulting Minecraft or live state.
     *
     * @param target domain target to inspect
     * @return whether it represents an entity rather than a block or exploration objective
     */
    public static boolean supportsTarget(QuestTargetType target) {
        return ENTITY_TARGETS.contains(target);
    }
}
